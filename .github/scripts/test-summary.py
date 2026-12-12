#!/usr/bin/env python3
"""Escribe en el Job Summary de GitHub la evidencia de pruebas.

Uso:
  test-summary.py junit  "<titulo>" <glob> [<glob> ...]
  test-summary.py jacoco "<titulo>" <glob> [<glob> ...]
  test-summary.py vitest-coverage "<titulo>" <coverage-summary.json>
  test-summary.py k6 "<titulo>" <k6-summary.json>
Falla (exit 1) solo si junit encuentra fallos/errores o no encuentra reportes.
"""
import glob
import json
import os
import sys
import xml.etree.ElementTree as ET


def out(text):
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if path:
        with open(path, "a", encoding="utf-8") as fh:
            fh.write(text + "\n")
    print(text)


def files(globs):
    found = []
    for g in globs:
        found.extend(glob.glob(g, recursive=True))
    return sorted(set(found))


def junit(title, globs):
    paths = files(globs)
    if not paths:
        out(f"### {title}\n\n:warning: No se encontraron reportes JUnit en `{' '.join(globs)}`.")
        return 1
    rows, tot = [], dict(tests=0, failures=0, errors=0, skipped=0)
    for p in paths:
        root = ET.parse(p).getroot()
        suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
        for s in suites:
            vals = {k: int(float(s.get(k, 0))) for k in tot}
            for k in tot:
                tot[k] += vals[k]
            rows.append((os.path.relpath(p), vals))
    out(f"### {title}\n")
    out("| Reporte | Tests | Fallos | Errores | Omitidos |\n|---|---:|---:|---:|---:|")
    for name, v in rows:
        out(f"| `{name}` | {v['tests']} | {v['failures']} | {v['errors']} | {v['skipped']} |")
    ok = tot["failures"] == 0 and tot["errors"] == 0
    icon = ":white_check_mark:" if ok else ":x:"
    out(f"\n{icon} **Total:** {tot['tests']} tests, {tot['failures']} fallos, {tot['errors']} errores, {tot['skipped']} omitidos\n")
    return 0 if ok else 1


def jacoco(title, globs):
    paths = files(globs)
    out(f"### {title}\n")
    if not paths:
        out("No hay reportes JaCoCo (módulos sin tests).\n")
        return 0
    out("| Servicio | Líneas cubiertas | Ramas cubiertas |\n|---|---:|---:|")
    for p in paths:
        service = p.split("services/")[1].split("/")[0] if "services/" in p else p
        c = {e.get("type"): e for e in ET.parse(p).getroot().findall("counter")}

        def pct(t):
            if t not in c:
                return "n/a"
            m, v = int(c[t].get("missed")), int(c[t].get("covered"))
            return f"{(100 * v / (m + v)) if m + v else 0:.1f}% ({v}/{m + v})"

        out(f"| {service} | {pct('LINE')} | {pct('BRANCH')} |")
    out("")
    return 0


def vitest_cov(title, path):
    out(f"### {title}\n")
    if not os.path.exists(path):
        out(":warning: No se generó coverage-summary.json\n")
        return 0
    t = json.load(open(path))["total"]
    out("| Métrica | Cobertura |\n|---|---:|")
    for k in ("lines", "statements", "functions", "branches"):
        out(f"| {k} | {t[k]['pct']}% ({t[k]['covered']}/{t[k]['total']}) |")
    out("")
    return 0


def k6(title, path):
    out(f"### {title}\n")
    if not os.path.exists(path):
        out(":x: No se generó el resumen de k6.\n")
        return 1
    m = json.load(open(path))["metrics"]

    def vals(name):
        # handleSummary anida en "values"; --summary-export los deja planos.
        metric = m.get(name, {})
        return metric.get("values", metric)

    reqs, dur, failed, checks = vals("http_reqs"), vals("http_req_duration"), vals("http_req_failed"), vals("checks")
    out("| Métrica | Valor |\n|---|---:|")
    out(f"| Peticiones | {reqs.get('count', 'n/a')} |")
    out(f"| Throughput | {reqs.get('rate', 0):.1f} req/s |")
    out(f"| Latencia media | {dur.get('avg', 0):.1f} ms |")
    out(f"| Latencia p(95) | {dur.get('p(95)', 0):.1f} ms (umbral < 500) |")
    out(f"| Errores HTTP | {(failed.get('rate', failed.get('value', 0))) * 100:.2f}% (umbral < 1%) |")
    if checks:
        out(f"| Checks OK | {(checks.get('rate', checks.get('value', 0))) * 100:.1f}% |")
    out("")
    return 0

if __name__ == "__main__":
    mode, title, *args = sys.argv[1:]
    fn = {"junit": junit, "jacoco": jacoco, "vitest-coverage": lambda t, a: vitest_cov(t, a[0]), "k6": lambda t, a: k6(t, a[0])}[mode]
    sys.exit(fn(title, args))
