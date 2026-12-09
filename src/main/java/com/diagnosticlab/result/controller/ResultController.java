
package com.diagnosticlab.result.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import com.diagnosticlab.result.dto.CreateResultRequest;
import com.diagnosticlab.result.dto.CorrectResultRequest;
import com.diagnosticlab.result.dto.ResultHistoryResponse;
import com.diagnosticlab.result.dto.ResultResponse;
import com.diagnosticlab.result.dto.VerifyResultRequest;
import com.diagnosticlab.result.service.ResultService;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}")
public class ResultController {

    private final ResultService resultService;

    public ResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    @PostMapping("/orders/{orderId}/order-tests/{orderTestId}/results")
    public ResponseEntity<ResultResponse> createResult(
            @PathVariable Long organizationId,
            @PathVariable Long orderId,
            @PathVariable Long orderTestId,
            @Valid @RequestBody CreateResultRequest request) {

        ResultResponse response = resultService.createResult(
                organizationId,
                orderId,
                orderTestId,
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/results/{resultId}")
    public ResponseEntity<ResultResponse> getResult(
            @PathVariable Long organizationId,
            @PathVariable Long resultId) {

        ResultResponse response = resultService.getResult(
                organizationId,
                resultId
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/results/{resultId}/history")
    public ResponseEntity<List<ResultHistoryResponse>> getResultHistory(
            @PathVariable Long organizationId,
            @PathVariable Long resultId) {

        List<ResultHistoryResponse> response =
                resultService.getResultHistory(
                        organizationId,
                        resultId
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/results/{resultId}/verify")
    public ResponseEntity<ResultResponse> verifyResult(
            @PathVariable Long organizationId,
            @PathVariable Long resultId,
            @Valid @RequestBody VerifyResultRequest request) {

        ResultResponse response = resultService.verifyResult(
                organizationId,
                resultId,
                request
        );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/results/{resultId}/correct")
    public ResponseEntity<ResultResponse> correctResult(
            @PathVariable Long organizationId,
            @PathVariable Long resultId,
            @Valid @RequestBody CorrectResultRequest request) {

        ResultResponse response = resultService.correctResult(
                organizationId,
                resultId,
                request
        );

        return ResponseEntity.ok(response);
    }
}
