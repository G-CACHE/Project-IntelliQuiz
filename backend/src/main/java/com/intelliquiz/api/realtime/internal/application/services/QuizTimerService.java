package com.intelliquiz.api.realtime.internal.application.services;

import com.intelliquiz.api.realtime.internal.presentation.dto.GameStateMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Server-authoritative timer service for quiz questions.
 * Manages countdown timers with automatic state transitions.
 */
@Service
public class QuizTimerService {

    private static final Logger logger = LoggerFactory.getLogger(QuizTimerService.class);

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);
    
    // Quiz ID -> Timer state
    private final Map<Long, TimerState> timers = new ConcurrentHashMap<>();
    
    private final QuizBroadcastService broadcastService;
    private final QuizSessionManager sessionManager;

    public QuizTimerService(QuizBroadcastService broadcastService, QuizSessionManager sessionManager) {
        this.broadcastService = broadcastService;
        this.sessionManager = sessionManager;
    }

    /**
     * Starts a buffer countdown (e.g., 10 seconds before round starts).
     * 
     * @param quizId the quiz ID
     * @param durationSeconds countdown duration
     * @param roundName the round name (e.g., "EASY", "MEDIUM")
     * @param onComplete callback when buffer completes
     */
    public void startBufferCountdown(Long quizId, int durationSeconds, String roundName, Runnable onComplete) {
        stopTimer(quizId); // Cancel any existing timer
        
        TimerState state = new TimerState(durationSeconds, durationSeconds, true, false, null);
        timers.put(quizId, state);
        
        // Broadcast initial state
        broadcastService.broadcastGameState(quizId, GameStateMessage.buffer(quizId, roundName, "GET READY!"));
        broadcastService.broadcastBufferTick(quizId, durationSeconds, roundName);
        
        // Schedule tick every second
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            TimerState current = timers.get(quizId);
            if (current == null || current.isPaused()) return;
            
            int remaining = current.remainingSeconds() - 1;
            
            if (remaining <= 0) {
                // Buffer complete
                stopTimer(quizId);
                broadcastService.broadcastBufferTick(quizId, 0, roundName);
                if (onComplete != null) {
                    try {
                        onComplete.run();
                    } catch (Exception e) {
                        logger.error("Error executing buffer completion callback for quiz {}: {}", quizId, e.getMessage(), e);
                    }
                }
            } else {
                // Update and broadcast atomically so paused/stopped state is not overwritten
                timers.computeIfPresent(quizId, (k, existing) -> existing.isPaused() ? existing : existing.withRemaining(remaining));
                broadcastService.broadcastBufferTick(quizId, remaining, roundName);
            }
        }, 1, 1, TimeUnit.SECONDS);
        
        timers.computeIfPresent(quizId, (k, existing) -> existing.withFuture(future));
        logger.info("Started buffer countdown for quiz {} ({} seconds)", quizId, durationSeconds);
    }

    /**
     * Starts a question timer.
     * 
     * @param quizId the quiz ID
     * @param questionId the question ID
     * @param durationSeconds timer duration
     * @param onExpired callback when timer expires
     */
    public void startQuestionTimer(Long quizId, Long questionId, int durationSeconds, Consumer<Long> onExpired) {
        stopTimer(quizId); // Cancel any existing timer
        
        TimerState state = new TimerState(durationSeconds, durationSeconds, true, false, null);
        timers.put(quizId, state);
        
        sessionManager.setCurrentQuestionId(quizId, questionId);
        
        // Broadcast initial tick
        broadcastService.broadcastTimerTick(quizId, durationSeconds, durationSeconds);
        
        // Schedule tick every second
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            TimerState current = timers.get(quizId);
            if (current == null || current.isPaused()) return;
            
            int remaining = current.remainingSeconds() - 1;
            
            if (remaining <= 0) {
                // Timer expired
                stopTimer(quizId);
                broadcastService.broadcastTimerExpired(quizId, current.totalSeconds());
                
                // Auto-transition to GRADING
                broadcastService.broadcastGameState(quizId, GameStateMessage.grading(quizId));
                
                if (onExpired != null) {
                    try {
                        onExpired.accept(questionId);
                    } catch (Exception e) {
                        logger.error("Error executing timer expiry callback for quiz {} question {}: {}", quizId, questionId, e.getMessage(), e);
                        // Attempt to broadcast REVEAL state to prevent frontend from being stuck
                        try {
                            broadcastService.broadcastGameState(quizId, GameStateMessage.reveal(quizId));
                        } catch (Exception fallbackError) {
                            logger.error("Failed to broadcast fallback state after callback error: {}", fallbackError.getMessage());
                        }
                    }
                }
            } else {
                // Update and broadcast atomically
                timers.computeIfPresent(quizId, (k, existing) -> existing.isPaused() ? existing : existing.withRemaining(remaining));
                broadcastService.broadcastTimerTick(quizId, remaining, current.totalSeconds());
            }
        }, 1, 1, TimeUnit.SECONDS);
        
        timers.computeIfPresent(quizId, (k, existing) -> existing.withFuture(future));
        logger.info("Started question timer for quiz {} question {} ({} seconds)", quizId, questionId, durationSeconds);
    }

    /**
     * Stops the timer for a quiz.
     */
    public void stopTimer(Long quizId) {
        TimerState state = timers.remove(quizId);
        if (state != null && state.future() != null) {
            state.future().cancel(false);
            logger.debug("Stopped timer for quiz {}", quizId);
        }
    }

    /**
     * Pauses the timer for a quiz (e.g., when host disconnects).
     */
    public void pauseTimer(Long quizId) {
        AtomicBoolean didPause = new AtomicBoolean(false);
        TimerState pausedState = timers.computeIfPresent(quizId, (k, state) -> {
            if (state.isActive() && !state.isPaused()) {
                if (state.future() != null) {
                    state.future().cancel(false);
                }
                didPause.set(true);
                return state.paused();
            }
            return state;
        });
        if (didPause.get() && pausedState != null) {
            broadcastService.broadcastTimerPaused(quizId, pausedState.remainingSeconds(), pausedState.totalSeconds());
            broadcastService.broadcastGameState(quizId, GameStateMessage.paused(quizId, "Timer paused"));
            logger.info("Paused timer for quiz {} at {} seconds", quizId, pausedState.remainingSeconds());
        }
    }

    /**
     * Resumes the timer for a quiz.
     * 
     * @param onExpired callback when timer expires
     */
    public void resumeTimer(Long quizId, Consumer<Long> onExpired) {
        AtomicBoolean didResume = new AtomicBoolean(false);
        TimerState resumedState = timers.computeIfPresent(quizId, (k, state) -> {
            if (!state.isPaused()) {
                return state;
            }
            didResume.set(true);
            return new TimerState(state.remainingSeconds(), state.totalSeconds(), true, false, null);
        });
        if (didResume.get() && resumedState != null) {
            int remaining = resumedState.remainingSeconds();
            int total = resumedState.totalSeconds();
            
            // Broadcast timer resume (game state broadcast is handled by GameFlowService)
            broadcastService.broadcastTimerTick(quizId, remaining, total);
            
            // Schedule remaining ticks
            Long questionId = sessionManager.getCurrentQuestionId(quizId).orElse(null);
            
            ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
                TimerState current = timers.get(quizId);
                if (current == null || current.isPaused()) return;
                
                int rem = current.remainingSeconds() - 1;
                
                if (rem <= 0) {
                    stopTimer(quizId);
                    broadcastService.broadcastTimerExpired(quizId, current.totalSeconds());
                    broadcastService.broadcastGameState(quizId, GameStateMessage.grading(quizId));
                    if (onExpired != null && questionId != null) {
                        try {
                            onExpired.accept(questionId);
                        } catch (Exception e) {
                            logger.error("Error executing resumed timer expiry callback for quiz {} question {}: {}", quizId, questionId, e.getMessage(), e);
                            try {
                                broadcastService.broadcastGameState(quizId, GameStateMessage.reveal(quizId));
                            } catch (Exception fallbackError) {
                                logger.error("Failed to broadcast fallback state after callback error: {}", fallbackError.getMessage());
                            }
                        }
                    }
                } else {
                    timers.computeIfPresent(quizId, (k, existing) -> existing.isPaused() ? existing : existing.withRemaining(rem));
                    broadcastService.broadcastTimerTick(quizId, rem, current.totalSeconds());
                }
            }, 1, 1, TimeUnit.SECONDS);
            
            timers.computeIfPresent(quizId, (k, existing) -> existing.withFuture(future));
            logger.info("Resumed timer for quiz {} with {} seconds remaining", quizId, remaining);
        }
    }

    /**
     * Checks if a timer is active for a quiz.
     */
    public boolean isTimerActive(Long quizId) {
        TimerState state = timers.get(quizId);
        return state != null && state.isActive() && !state.isPaused();
    }

    /**
     * Starts a global timer for NON_LINEAR quiz mode.
     * Broadcasts timer ticks and invokes onExpired when the global time runs out.
     *
     * @param quizId          the quiz ID
     * @param durationSeconds total duration in seconds
     * @param onExpired       callback when global timer expires
     */
    public void startGlobalTimer(Long quizId, int durationSeconds, Runnable onExpired) {
        stopTimer(quizId);

        TimerState state = new TimerState(durationSeconds, durationSeconds, true, false, null);
        timers.put(quizId, state);

        broadcastService.broadcastTimerTick(quizId, durationSeconds, durationSeconds);

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            TimerState current = timers.get(quizId);
            if (current == null || current.isPaused()) return;

            int remaining = current.remainingSeconds() - 1;

            if (remaining <= 0) {
                stopTimer(quizId);
                broadcastService.broadcastTimerExpired(quizId, current.totalSeconds());
                broadcastService.broadcastGameState(quizId, GameStateMessage.grading(quizId));
                if (onExpired != null) {
                    try {
                        onExpired.run();
                    } catch (Exception e) {
                        logger.error("Error executing global timer expiry callback for quiz {}: {}", quizId, e.getMessage(), e);
                        // Ensure clients are never stuck in GRADING after an expiry callback failure.
                        broadcastService.broadcastGameState(
                                quizId,
                                GameStateMessage.roundSummary(quizId, "Error during auto-grading")
                        );
                    }
                }
            } else {
                timers.computeIfPresent(quizId, (k, existing) -> existing.isPaused() ? existing : existing.withRemaining(remaining));
                broadcastService.broadcastTimerTick(quizId, remaining, current.totalSeconds());
            }
        }, 1, 1, TimeUnit.SECONDS);

        timers.computeIfPresent(quizId, (k, existing) -> existing.withFuture(future));
        logger.info("Started global timer for quiz {} ({} seconds)", quizId, durationSeconds);
    }

    /**
     * Resumes a paused global timer for Class mode.
     * Uses a Runnable callback because Class mode grades the full quiz on expiry.
     */
    public void resumeGlobalTimer(Long quizId, Runnable onExpired) {
        AtomicBoolean didResume = new AtomicBoolean(false);
        TimerState resumedState = timers.computeIfPresent(quizId, (k, state) -> {
            if (!state.isPaused()) {
                return state;
            }
            didResume.set(true);
            return new TimerState(state.remainingSeconds(), state.totalSeconds(), true, false, null);
        });
        if (!didResume.get() || resumedState == null) {
            return;
        }

        int remaining = resumedState.remainingSeconds();
        int total = resumedState.totalSeconds();

        broadcastService.broadcastTimerTick(quizId, remaining, total);

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            TimerState current = timers.get(quizId);
            if (current == null || current.isPaused()) return;

            int rem = current.remainingSeconds() - 1;

            if (rem <= 0) {
                stopTimer(quizId);
                broadcastService.broadcastTimerExpired(quizId, current.totalSeconds());
                broadcastService.broadcastGameState(quizId, GameStateMessage.grading(quizId));
                if (onExpired != null) {
                    try {
                        onExpired.run();
                    } catch (Exception e) {
                        logger.error("Error executing resumed global timer callback for quiz {}: {}", quizId, e.getMessage(), e);
                        broadcastService.broadcastGameState(
                                quizId,
                                GameStateMessage.roundSummary(quizId, "Error during auto-grading")
                        );
                    }
                }
            } else {
                timers.computeIfPresent(quizId, (k, existing) -> existing.isPaused() ? existing : existing.withRemaining(rem));
                broadcastService.broadcastTimerTick(quizId, rem, current.totalSeconds());
            }
        }, 1, 1, TimeUnit.SECONDS);

        timers.computeIfPresent(quizId, (k, existing) -> existing.withFuture(future));
        logger.info("Resumed global timer for quiz {} with {} seconds remaining", quizId, remaining);
    }

    /**
     * Checks if a timer is paused for a quiz.
     */
    public boolean isTimerPaused(Long quizId) {
        TimerState state = timers.get(quizId);
        return state != null && state.isPaused();
    }

    /**
     * Gets the remaining seconds for a quiz timer.
     */
    public int getRemainingSeconds(Long quizId) {
        TimerState state = timers.get(quizId);
        return state != null ? state.remainingSeconds() : 0;
    }

    /**
     * Gets the total seconds for a quiz timer.
     */
    public int getTotalSeconds(Long quizId) {
        TimerState state = timers.get(quizId);
        return state != null ? state.totalSeconds() : 0;
    }

    /**
     * Timer state record.
     */
    private record TimerState(
            int remainingSeconds,
            int totalSeconds,
            boolean isActive,
            boolean isPaused,
            ScheduledFuture<?> future
    ) {
        TimerState withRemaining(int remaining) {
            return new TimerState(remaining, totalSeconds, isActive, isPaused, future);
        }
        
        TimerState withFuture(ScheduledFuture<?> newFuture) {
            return new TimerState(remainingSeconds, totalSeconds, isActive, isPaused, newFuture);
        }
        
        TimerState paused() {
            return new TimerState(remainingSeconds, totalSeconds, isActive, true, null);
        }
    }
}
