package org.generation.italy.javita158.dtos.company;

import org.generation.italy.javita158.model.company.Employee;

public class EmployeeManagerView {

    private Integer employeeId;
    private String employeeLastName;
    private String managerLastName;

    public EmployeeManagerView(Integer employeeId, String employeeLastName, String managerLastName) {
        this.employeeId = employeeId;
        this.employeeLastName = employeeLastName;
        this.managerLastName = managerLastName;
    }

    public EmployeeManagerView() {}

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeLastName() {
        return employeeLastName;
    }

    public void setEmployeeLastName(String employeeLastName) {
        this.employeeLastName = employeeLastName;
    }

    public String getManagerLastName() {
        return managerLastName;
    }

    public void setManagerLastName(String managerLastName) {
        this.managerLastName = managerLastName;
    }
}
