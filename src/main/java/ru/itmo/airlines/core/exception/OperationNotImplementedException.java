package ru.itmo.airlines.core.exception;

public class OperationNotImplementedException extends RuntimeException {
    public OperationNotImplementedException(String operation) {
        super("Метод " + operation + " ожидает реализации");
    }
}
