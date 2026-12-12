package com.intelliquiz.api.team.internal.presentation.controllers;

import com.intelliquiz.api.quiz.QuizFacade;
import com.intelliquiz.api.team.internal.application.services.TeamRegistrationService;
import com.intelliquiz.api.team.internal.domain.entities.Team;
import com.intelliquiz.api.team.internal.presentation.dto.request.CreateTeamRequest;
import com.intelliquiz.api.shared.dto.ErrorResponse;
import com.intelliquiz.api.shared.enums.SystemRole;
import com.intelliquiz.api.shared.security.SecurityUtils;
import com.intelliquiz.api.team.internal.presentation.dto.response.TeamResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for team management.
 * Requires authentication for all endpoints.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Teams", description = "Team registration and management. Requires JWT authentication.")
@SecurityRequirement(name = "bearerAuth")
public class TeamController {

    private final TeamRegistrationService teamRegistrationService;
    private final QuizFacade quizFacade;

    public TeamController(TeamRegistrationService teamRegistrationService,
                          QuizFacade quizFacade) {
        this.teamRegistrationService = teamRegistrationService;
        this.quizFacade = quizFacade;
    }

    /**
     * Lists all teams for a quiz.
     */
    @GetMapping("/quizzes/{quizId}/teams")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(
            summary = "List teams for a quiz",
            description = "Retrieves all teams registered for a specific quiz."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Teams retrieved successfully",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = TeamResponse.class)))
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
    public ResponseEntity<List<TeamResponse>> getTeams(
            @Parameter(description = "Unique identifier of the quiz", required = true)
            @PathVariable Long quizId,
            Authentication auth) {
        Long userId = SecurityUtils.extractUserId(auth);
        SystemRole role = SecurityUtils.extractRole(auth);
        quizFacade.verifyQuizAccess(quizId, userId, role);
        List<Team> teams = teamRegistrationService.getTeamsByQuiz(quizId);
        List<TeamResponse> responses = teams.stream()
                .map(TeamResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    /**
     * Registers a new team for a quiz.
     * Returns the team with generated access code.
     */
    @PostMapping("/quizzes/{quizId}/teams")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(
            summary = "Register a team",
            description = "Registers a new team for a quiz and generates a unique access code for the team."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Team registered successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TeamResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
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
    public ResponseEntity<TeamResponse> registerTeam(
            @Parameter(description = "Unique identifier of the quiz", required = true)
            @PathVariable Long quizId,
            @Valid @RequestBody CreateTeamRequest request,
            Authentication auth) {
        Long userId = SecurityUtils.extractUserId(auth);
        SystemRole role = SecurityUtils.extractRole(auth);
        quizFacade.verifyQuizAccess(quizId, userId, role);
        Team team = teamRegistrationService.registerTeam(quizId, request.name(), request.members());
        return ResponseEntity.status(HttpStatus.CREATED).body(TeamResponse.from(team));
    }

    /**
     * Removes a team.
     */
    @DeleteMapping("/teams/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(
            summary = "Remove a team",
            description = "Removes a team and all associated submissions."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Team removed successfully"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Unauthorized - JWT token missing or invalid",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Team not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    public ResponseEntity<Void> removeTeam(
            @Parameter(description = "Unique identifier of the team", required = true)
            @PathVariable Long id,
            Authentication auth) {
        Team team = teamRegistrationService.getTeam(id);
        Long userId = SecurityUtils.extractUserId(auth);
        SystemRole role = SecurityUtils.extractRole(auth);
        quizFacade.verifyQuizAccess(team.getQuizId(), userId, role);
        teamRegistrationService.removeTeam(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Resets all team scores for a quiz to zero.
     */
    @PostMapping("/quizzes/{quizId}/teams/reset-scores")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(
            summary = "Reset team scores",
            description = "Resets all team scores for a quiz to zero."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Team scores reset successfully"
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
    public ResponseEntity<Void> resetTeamScores(
            @Parameter(description = "Unique identifier of the quiz", required = true)
            @PathVariable Long quizId,
            Authentication auth) {
        Long userId = SecurityUtils.extractUserId(auth);
        SystemRole role = SecurityUtils.extractRole(auth);
        quizFacade.verifyQuizAccess(quizId, userId, role);
        teamRegistrationService.resetTeamScores(quizId);
        return ResponseEntity.ok().build();
    }
}
