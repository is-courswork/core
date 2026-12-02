package ru.itmo.airlines.core.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.itmo.airlines.core.api.RunSettingsApi;
import ru.itmo.airlines.core.api.model.PutRunSettingsRequest;
import ru.itmo.airlines.core.api.model.RunSettingsResponse;
import ru.itmo.airlines.core.mapper.RunSettingsMapper;
import ru.itmo.airlines.core.service.RunSettingsService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class RunSettingsController {

    private final RunSettingsService settingsService;
    private final RunSettingsMapper settingsMapper;

    @GetMapping(
        value = RunSettingsApi.PATH_GET_RUN_SETTINGS,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public RunSettingsResponse getRunSettings(
        @PathVariable("runId") UUID runId
    ) {
        return settingsMapper.toResponse(settingsService.get(runId));
    }

    @PutMapping(
        value = RunSettingsApi.PATH_PUT_RUN_SETTINGS,
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<RunSettingsResponse> putRunSettings(
        @PathVariable("runId") UUID runId,
        @Valid @RequestBody PutRunSettingsRequest request
    ) {
        var result = settingsService.put(
            runId,
            settingsMapper.toDto(request)
        );

        HttpStatus status = result.created()
            ? HttpStatus.CREATED
            : HttpStatus.OK;

        return ResponseEntity.status(status)
            .body(settingsMapper.toResponse(result.settings()));
    }
}
