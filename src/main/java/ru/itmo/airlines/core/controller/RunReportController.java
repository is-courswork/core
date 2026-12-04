package ru.itmo.airlines.core.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.airlines.core.api.RunReportApi;
import ru.itmo.airlines.core.api.model.RunReportResponse;
import ru.itmo.airlines.core.service.RunReportService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class RunReportController implements RunReportApi {

    private final RunReportService reports;

    @Override
    public RunReportResponse getRunReport(UUID runId) {
        return reports.get(runId);
    }
}
