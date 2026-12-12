package com.farmalink.identity.infrastructure.adapter.out.directory;

import com.farmalink.identity.domain.port.out.DirectoryAuthenticationPort;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import javax.naming.ldap.InitialLdapContext;
import javax.naming.ldap.LdapContext;
import javax.naming.ldap.StartTlsRequest;
import javax.naming.ldap.StartTlsResponse;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LdapDirectoryAuthenticationAdapter implements DirectoryAuthenticationPort {

    private static final Logger log = LoggerFactory.getLogger(LdapDirectoryAuthenticationAdapter.class);

    private final String environment;
    private final String domain;
    private final String url;
    private final String bindPassword;

    public LdapDirectoryAuthenticationAdapter(
            @Value("${app.service.environment:local}") String environment,
            @Value("${app.auth.active-directory.domain:corp.farmalink.local}") String domain,
            @Value("${app.auth.active-directory.url:ldap://localhost:389}") String url,
            @Value("${SAMBA_ADMIN_PASSWORD:}") String sambaAdminPassword
    ) {
        String resolvedEnv = firstNonBlank(System.getenv("APP_ENV"), readDotEnvValue("APP_ENV"), environment, "local");
        String resolvedDomain = firstNonBlank(System.getenv("AD_DOMAIN"), readDotEnvValue("AD_DOMAIN"), domain, "corp.farmalink.local");
        String resolvedUrl = firstNonBlank(System.getenv("AD_URL"), readDotEnvValue("AD_URL"), url, "ldap://localhost:389");
        String resolvedAdminPass = firstNonBlank(System.getenv("SAMBA_ADMIN_PASSWORD"), readDotEnvValue("SAMBA_ADMIN_PASSWORD"), sambaAdminPassword, "");

        this.environment = resolvedEnv.trim();
        this.domain = resolvedDomain.trim().toLowerCase(Locale.ROOT);
        this.url = validateAndNormalizeLdapUrl(this.environment, resolvedUrl);
        this.bindPassword = resolvedAdminPass.trim();
    }

    @Override
    public DirectoryAuthResult authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Usuario y contraseña de directorio son obligatorios");
        }
        String cleanUser = username.trim();
        boolean isLocal = "local".equalsIgnoreCase(this.environment);
        String baseDn = toBaseDn(this.domain);

        try {
            UserEntry entry = lookupUserAndGroups(cleanUser, baseDn, isLocal);
            String bindPrincipal = (entry != null && entry.distinguishedName != null && !entry.distinguishedName.isBlank())
                    ? entry.distinguishedName
                    : cleanUser;

            verifyBind(bindPrincipal, password, isLocal);

            List<String> groupNames = entry != null ? entry.groups : List.of();
            if (groupNames.isEmpty()) {
                groupNames = queryGroupsByDn(bindPrincipal, baseDn, isLocal);
            }

            List<String> roles = mapGroupsToRoles(groupNames);
            String principalName = (entry != null && entry.userPrincipalName != null && !entry.userPrincipalName.isBlank())
                    ? entry.userPrincipalName
                    : cleanUser;
            String displayName = (entry != null && entry.displayName != null && !entry.displayName.isBlank())
                    ? entry.displayName + " (" + this.domain.toUpperCase(Locale.ROOT) + ")"
                    : formatDisplayName(principalName, this.domain);

            return new DirectoryAuthResult(true, principalName, displayName, roles);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Fallo al autenticar usuario '{}' contra AD ({}): {}", cleanUser, this.url, ex.getMessage());
            throw new SecurityException("Credenciales o conexión de Active Directory inválidas", ex);
        }
    }

    private UserEntry lookupUserAndGroups(String identifier, String baseDn, boolean isLocal) {
        if (this.bindPassword == null || this.bindPassword.isBlank()) {
            return null;
        }
        String adminDn = "CN=Administrator,CN=Users," + baseDn;
        TlsContextHandle handle = null;
        try {
            handle = openEncryptedContext(adminDn, this.bindPassword, isLocal);
            LdapContext ctx = handle.context();

            SearchControls controls = new SearchControls();
            controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
            controls.setReturningAttributes(new String[]{
                "distinguishedName",
                "userPrincipalName",
                "sAMAccountName",
                "displayName",
                "memberOf"
            });

            String escaped = escapeLdapFilter(identifier);
            String filter = "(&(objectClass=user)(|(userPrincipalName=" + escaped + ")(sAMAccountName=" + escaped + ")(mail=" + escaped + ")))";
            NamingEnumeration<SearchResult> results = ctx.search(baseDn, filter, controls);
            if (!results.hasMore()) {
                return null;
            }
            SearchResult sr = results.next();
            Attributes attrs = sr.getAttributes();

            String dn = attrString(attrs, "distinguishedName");
            if (dn == null || dn.isBlank()) {
                dn = sr.getNameInNamespace();
            }
            String upn = attrString(attrs, "userPrincipalName");
            String disp = attrString(attrs, "displayName");
            List<String> groups = extractGroupNames(attrs.get("memberOf"));

            return new UserEntry(dn, upn, disp, groups);
        } catch (Exception ex) {
            log.debug("No se pudo buscar usuario '{}' previamente en AD: {}", identifier, ex.getMessage());
            return null;
        } finally {
            closeHandle(handle);
        }
    }

    private List<String> queryGroupsByDn(String userDn, String baseDn, boolean isLocal) {
        if (userDn == null || userDn.isBlank() || this.bindPassword == null || this.bindPassword.isBlank()) {
            return List.of();
        }
        String adminDn = "CN=Administrator,CN=Users," + baseDn;
        TlsContextHandle handle = null;
        try {
            handle = openEncryptedContext(adminDn, this.bindPassword, isLocal);
            Attributes attrs = handle.context().getAttributes(userDn, new String[]{"memberOf"});
            return extractGroupNames(attrs.get("memberOf"));
        } catch (Exception ex) {
            return List.of();
        } finally {
            closeHandle(handle);
        }
    }

    private void verifyBind(String principal, String password, boolean isLocal) throws Exception {
        TlsContextHandle handle = null;
        try {
            handle = openEncryptedContext(principal, password, isLocal);
            handle.context().getAttributes("", new String[]{"defaultNamingContext"});
        } finally {
            closeHandle(handle);
        }
    }

    private TlsContextHandle openEncryptedContext(String principal, String password, boolean isLocal) throws Exception {
        LdapContext ctx = new InitialLdapContext(baseContextEnv(isLocal), null);
        StartTlsResponse tls = null;
        try {
            if (!this.url.toLowerCase(Locale.ROOT).startsWith("ldaps://")) {
                tls = (StartTlsResponse) ctx.extendedOperation(new StartTlsRequest());
                if (isLocal) {
                    tls.setHostnameVerifier(new HostnameVerifier() {
                        @Override
                        public boolean verify(String hostname, SSLSession session) {
                            return true;
                        }
                    });
                    tls.negotiate(createLocalTrustAllSslContext().getSocketFactory());
                } else {
                    tls.negotiate();
                }
            }
            ctx.addToEnvironment(Context.SECURITY_AUTHENTICATION, "simple");
            ctx.addToEnvironment(Context.SECURITY_PRINCIPAL, principal);
            ctx.addToEnvironment(Context.SECURITY_CREDENTIALS, password);
            ctx.reconnect(null);
            return new TlsContextHandle(ctx, tls);
        } catch (Exception ex) {
            closeHandle(new TlsContextHandle(ctx, tls));
            throw ex;
        }
    }

    private Hashtable<String, Object> baseContextEnv(boolean isLocal) {
        Hashtable<String, Object> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, this.url);
        env.put("com.sun.jndi.ldap.connect.timeout", "5000");
        env.put("com.sun.jndi.ldap.read.timeout", "5000");
        if (isLocal && this.url.toLowerCase(Locale.ROOT).startsWith("ldaps://")) {
            env.put("java.naming.ldap.factory.socket", LocalTrustAllLdapsSocketFactory.class.getName());
            env.put("com.sun.jndi.ldap.object.disableEndpointIdentification", "true");
        }
        return env;
    }

    private static void closeHandle(TlsContextHandle handle) {
        if (handle == null) {
            return;
        }
        if (handle.tls() != null) {
            try {
                handle.tls().close();
            } catch (Exception ignored) {
            }
        }
        if (handle.context() != null) {
            try {
                handle.context().close();
            } catch (Exception ignored) {
            }
        }
    }

    private static String firstNonBlank(String... candidates) {
        if (candidates == null) {
            return "";
        }
        for (String c : candidates) {
            if (c != null && !c.isBlank()) {
                return c;
            }
        }
        return "";
    }

    private static String readDotEnvValue(String key) {
        List<Path> paths = List.of(
                Path.of(".env"),
                Path.of("..", ".env"),
                Path.of("..", "..", ".env"),
                Path.of("..", "..", "..", ".env")
        );
        for (Path p : paths) {
            try {
                if (Files.isRegularFile(p)) {
                    for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                        String trimmed = line.trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                            continue;
                        }
                        int eq = trimmed.indexOf('=');
                        if (eq > 0 && trimmed.substring(0, eq).trim().equals(key)) {
                            String val = trimmed.substring(eq + 1).trim();
                            if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                                val = val.substring(1, val.length() - 1);
                            }
                            if (!val.isBlank()) {
                                return val;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    private static String attrString(Attributes attrs, String attrName) {
        if (attrs == null) {
            return null;
        }
        Attribute attr = attrs.get(attrName);
        if (attr == null) {
            return null;
        }
        try {
            Object val = attr.get();
            return val == null ? null : val.toString().trim();
        } catch (Exception ex) {
            return null;
        }
    }

    private static List<String> extractGroupNames(Attribute memberOfAttr) {
        List<String> names = new ArrayList<>();
        if (memberOfAttr == null) {
            return names;
        }
        try {
            NamingEnumeration<?> all = memberOfAttr.getAll();
            while (all.hasMore()) {
                Object val = all.next();
                if (val == null) {
                    continue;
                }
                String dn = val.toString();
                for (String part : dn.split(",")) {
                    String trimmed = part.trim();
                    if (trimmed.regionMatches(true, 0, "CN=", 0, 3)) {
                        names.add(trimmed.substring(3).trim());
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return names;
    }

    private static String escapeLdapFilter(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\5c");
                case '*' -> sb.append("\\2a");
                case '(' -> sb.append("\\28");
                case ')' -> sb.append("\\29");
                case '\0' -> sb.append("\\00");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String validateAndNormalizeLdapUrl(String environment, String rawUrl) {
        String normalizedEnv = environment == null ? "local" : environment.trim().toLowerCase(Locale.ROOT);
        String cleanUrl = rawUrl == null ? "" : rawUrl.trim();
        if (cleanUrl.isBlank()) {
            throw new IllegalStateException("La URL de Active Directory (AD_URL) no puede estar vacía");
        }
        URI uri = URI.create(cleanUrl);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        int port = uri.getPort();

        if (!"local".equals(normalizedEnv)) {
            if (!"ldaps".equals(scheme)) {
                throw new IllegalStateException(
                        "Fuera de entorno local (" + normalizedEnv + ") se requiere LDAPS en el puerto 636, recibido: " + cleanUrl
                );
            }
            if (port != 636) {
                throw new IllegalStateException(
                        "Fuera de entorno local (" + normalizedEnv + ") LDAPS debe usar el puerto 636, recibido: " + port
                );
            }
        }
        return cleanUrl;
    }

    private List<String> mapGroupsToRoles(List<String> groups) {
        Set<String> mapped = new LinkedHashSet<>();
        if (groups != null) {
            for (String group : groups) {
                if (group == null) {
                    continue;
                }
                String value = group.trim().toUpperCase(Locale.ROOT);
                if (value.contains("FARMALINK-ADMIN") || value.endsWith("_ADMIN") || value.equals("ADMIN")) {
                    mapped.add("ADMIN");
                }
                if (value.contains("FARMALINK-COMPANY") || value.endsWith("_COMPANY") || value.equals("COMPANY")) {
                    mapped.add("COMPANY");
                }
                if (value.contains("FARMALINK-PHARMACY") || value.endsWith("_PHARMACY") || value.equals("PHARMACY")) {
                    mapped.add("PHARMACY");
                }
            }
        }
        if (mapped.isEmpty()) {
            mapped.add("COMPANY");
        }
        return new ArrayList<>(mapped);
    }

    private static String toBaseDn(String domainName) {
        if (domainName == null || domainName.isBlank()) {
            return "DC=corp,DC=farmalink,DC=local";
        }
        String[] parts = domainName.trim().split("\\.");
        List<String> dcParts = new ArrayList<>();
        for (String part : parts) {
            if (!part.isBlank()) {
                dcParts.add("DC=" + part.trim());
            }
        }
        return dcParts.isEmpty() ? "DC=corp,DC=farmalink,DC=local" : String.join(",", dcParts);
    }

    private String formatDisplayName(String principal, String adDomain) {
        if (principal == null || principal.isBlank()) {
            return "AD User";
        }
        String base = principal.contains("@") ? principal.substring(0, principal.indexOf('@')) : principal;
        String[] parts = base.replace('.', ' ').replace('_', ' ').split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isBlank()) {
                sb.append(Character.toUpperCase(part.charAt(0)))
                        .append(part.substring(1).toLowerCase(Locale.ROOT))
                        .append(" ");
            }
        }
        String formatted = sb.toString().trim();
        return adDomain == null || adDomain.isBlank() ? formatted : formatted + " (" + adDomain.toUpperCase(Locale.ROOT) + ")";
    }

    private record TlsContextHandle(LdapContext context, StartTlsResponse tls) {}

    private record UserEntry(
            String distinguishedName,
            String userPrincipalName,
            String displayName,
            List<String> groups
    ) {}

    private static SSLContext createLocalTrustAllSslContext() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public void checkClientTrusted(X509Certificate[] chain, String authType) {}

                    @Override
                    public void checkServerTrusted(X509Certificate[] chain, String authType) {}

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }
                }
            };
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());
            return sslContext;
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo inicializar SSLContext local para LDAPS/StartTLS", ex);
        }
    }

    public static final class LocalTrustAllLdapsSocketFactory extends SSLSocketFactory {
        private static volatile SSLSocketFactory delegateFactory = createLocalTrustAllSslContext().getSocketFactory();

        public static LocalTrustAllLdapsSocketFactory getDefault() {
            return new LocalTrustAllLdapsSocketFactory();
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegateFactory.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegateFactory.getSupportedCipherSuites();
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            return delegateFactory.createSocket(s, host, port, autoClose);
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return delegateFactory.createSocket(host, port);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return delegateFactory.createSocket(host, port, localHost, localPort);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return delegateFactory.createSocket(host, port);
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            return delegateFactory.createSocket(address, port, localAddress, localPort);
        }
    }
}