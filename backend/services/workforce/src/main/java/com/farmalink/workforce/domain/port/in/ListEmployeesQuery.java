package com.farmalink.workforce.domain.port.in;

import com.farmalink.workforce.domain.model.EmployeeStatus;

/**
 * Filtros de la lista de empleados. {@code query} busca por nombre, id o área.
 * Los campos nulos o vacíos no filtran.
 */
public record ListEmployeesQuery(
        String companyId,
        String query,
        EmployeeStatus status,
        int page,
        int size
) {
}
