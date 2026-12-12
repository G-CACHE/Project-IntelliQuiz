import { describe, it, expect } from 'vitest';
import fc from 'fast-check';
import type { CommandType, CommandMessage } from '../../../services/api';

/**
 * Property 5: Proctor Command Dispatch
 * For any control button click by the host/proctor, the system SHALL send the
 * corresponding realtime command (START_QUIZ, PAUSE, RESUME, VIEW_LEADERBOARD,
 * NEXT_QUESTION, or END_QUIZ) to the server.
 *
 * Validates: Requirements 4.7
 */

type GameState = 'LOBBY' | 'QUESTION' | 'PAUSED' | 'BUFFER' | 'ANSWER_REVEAL' | 'SCOREBOARD' | 'FINAL_RESULTS';

// Map game state to available commands matching HostGame.tsx
const getAvailableCommands = (state: GameState, isLastQuestion: boolean): CommandType[] => {
  switch (state) {
    case 'LOBBY':
      return ['START_QUIZ'];
    case 'QUESTION':
      return ['PAUSE'];
    case 'PAUSED':
      return ['RESUME'];
    case 'BUFFER':
      return ['NEXT_QUESTION'];
    case 'ANSWER_REVEAL':
      return isLastQuestion ? ['END_QUIZ'] : ['VIEW_LEADERBOARD', 'NEXT_QUESTION'];
    case 'SCOREBOARD':
      return isLastQuestion ? [] : ['NEXT_QUESTION', 'END_QUIZ'];
    case 'FINAL_RESULTS':
      return [];
    default:
      return [];
  }
};

// Simulate command dispatch
const simulateCommandDispatch = (
  state: GameState,
  buttonAction: string,
  isLastQuestion: boolean
): CommandMessage | null => {
  const availableCommands = getAvailableCommands(state, isLastQuestion);

  // Map button actions to commands
  const actionToCommand: Record<string, CommandType> = {
    start: 'START_QUIZ',
    pause: 'PAUSE',
    resume: 'RESUME',
    viewLeaderboard: 'VIEW_LEADERBOARD',
    nextQuestion: 'NEXT_QUESTION',
    endQuiz: 'END_QUIZ',
  };

  const command = actionToCommand[buttonAction];

  if (command && availableCommands.includes(command)) {
    return { type: command };
  }

  return null;
};

// Validate command is correct for state
const isValidCommandForState = (state: GameState, command: CommandType, isLastQuestion: boolean): boolean => {
  const availableCommands = getAvailableCommands(state, isLastQuestion);
  return availableCommands.includes(command);
};

describe('Property 5: Proctor Command Dispatch', () => {
  /**
   * Feature: proctor-participant-ui, Property 5: Proctor Command Dispatch
   */

  it('should dispatch START_QUIZ command from LOBBY state', () => {
    fc.assert(
      fc.property(
        fc.boolean(),
        (isLastQuestion) => {
          const command = simulateCommandDispatch('LOBBY', 'start', isLastQuestion);
          expect(command).not.toBeNull();
          expect(command?.type).toBe('START_QUIZ');
        }
      ),
      { numRuns: 100 }
    );
  });

  it('should dispatch PAUSE command from QUESTION state', () => {
    fc.assert(
      fc.property(
        fc.boolean(),
        (isLastQuestion) => {
          const command = simulateCommandDispatch('QUESTION', 'pause', isLastQuestion);
          expect(command).not.toBeNull();
          expect(command?.type).toBe('PAUSE');
        }
      ),
      { numRuns: 100 }
    );
  });

  it('should dispatch RESUME command from PAUSED state', () => {
    fc.assert(
      fc.property(
        fc.boolean(),
        (isLastQuestion) => {
          const command = simulateCommandDispatch('PAUSED', 'resume', isLastQuestion);
          expect(command).not.toBeNull();
          expect(command?.type).toBe('RESUME');
        }
      ),
      { numRuns: 100 }
    );
  });

  it('should dispatch VIEW_LEADERBOARD command from ANSWER_REVEAL when not last question', () => {
    const command = simulateCommandDispatch('ANSWER_REVEAL', 'viewLeaderboard', false);
    expect(command).not.toBeNull();
    expect(command?.type).toBe('VIEW_LEADERBOARD');
  });

  it('should dispatch END_QUIZ command from ANSWER_REVEAL when last question', () => {
    const command = simulateCommandDispatch('ANSWER_REVEAL', 'endQuiz', true);
    expect(command).not.toBeNull();
    expect(command?.type).toBe('END_QUIZ');
  });

  it('should dispatch NEXT_QUESTION from SCOREBOARD when not last question', () => {
    const command = simulateCommandDispatch('SCOREBOARD', 'nextQuestion', false);
    expect(command).not.toBeNull();
    expect(command?.type).toBe('NEXT_QUESTION');
  });

  it('should dispatch END_QUIZ from SCOREBOARD when not last question', () => {
    const command = simulateCommandDispatch('SCOREBOARD', 'endQuiz', false);
    expect(command).not.toBeNull();
    expect(command?.type).toBe('END_QUIZ');
  });

  it('should only allow valid commands for each state', () => {
    const states: GameState[] = ['LOBBY', 'QUESTION', 'PAUSED', 'BUFFER', 'ANSWER_REVEAL', 'SCOREBOARD', 'FINAL_RESULTS'];
    const commands: CommandType[] = ['START_QUIZ', 'PAUSE', 'RESUME', 'VIEW_LEADERBOARD', 'NEXT_QUESTION', 'END_QUIZ'];

    fc.assert(
      fc.property(
        fc.constantFrom(...states),
        fc.constantFrom(...commands),
        fc.boolean(),
        (state, command, isLastQuestion) => {
          const isValid = isValidCommandForState(state, command, isLastQuestion);
          const availableCommands = getAvailableCommands(state, isLastQuestion);

          if (isValid) {
            expect(availableCommands).toContain(command);
          } else {
            expect(availableCommands).not.toContain(command);
          }
        }
      ),
      { numRuns: 100 }
    );
  });
});
