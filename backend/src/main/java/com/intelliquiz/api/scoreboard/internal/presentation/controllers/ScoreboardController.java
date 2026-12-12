package com.intelliquiz.api.scoreboard.internal.presentation.controllers;

import com.intelliquiz.api.quiz.QuizFacade;
import com.intelliquiz.api.scoreboard.internal.application.query.ScoreboardQueryService;
import com.intelliquiz.api.scoreboard.internal.domain.entities.ScoreboardEntry;
import com.intelliquiz.api.scoreboard.internal.presentation.dto.response.ScoreboardResponse;
import com.intelliquiz.api.shared.dto.ErrorResponse;
import com.intelliquiz.api.shared.enums.SystemRole;
import com.intelliquiz.api.shared.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for scoreboard operations.
 * CQRS read-only endpoint — reads from denormalized scoreboard_entries table.
 */
@RestController
@RequestMapping("/api/quizzes/{quizId}/scoreboard")
@Tag(name = "Scoreboard", description = "Quiz scoreboard and rankings. Requires JWT authentication.")
@SecurityRequirement(name = "bearerAuth")
public class ScoreboardController {

    private final ScoreboardQueryService queryService;
    private final QuizFacade quizFacade;

    public ScoreboardController(ScoreboardQueryService queryService, QuizFacade quizFacade) {
        this.queryService = queryService;
        this.quizFacade = quizFacade;
    }

    /**
     * Gets the scoreboard for a quiz with rankings.
     * Teams are sorted by score descending, with ties handled by same rank.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(
            summary = "Get quiz scoreboard",
            description = "Retrieves the scoreboard for a quiz with team rankings. Teams are sorted by score in descending order, with ties receiving the same rank."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Scoreboard retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ScoreboardResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Unauthorized - JWT token missing or invalid",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Quiz not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    public ResponseEntity<ScoreboardResponse> getScoreboard(
            @Parameter(description = "Unique identifier of the quiz", required = true)
            @PathVariable Long quizId,
            Authentication auth) {
        Long userId = SecurityUtils.extractUserId(auth);
        SystemRole role = SecurityUtils.extractRole(auth);
        quizFacade.verifyQuizAccess(quizId, userId, role);
        List<ScoreboardEntry> entries = queryService.getScoreboard(quizId);

        List<ScoreboardResponse.ScoreboardEntry> responseEntries = entries.stream()
                .map(entry -> new ScoreboardResponse.ScoreboardEntry(
                        entry.getRank(),
                        entry.getTeamName(),
                        entry.getScore(),
                        entry.getTeamId()
                ))
                .toList();

        ScoreboardResponse response = new ScoreboardResponse(quizId, responseEntries);
        return ResponseEntity.ok(response);
    }
}
