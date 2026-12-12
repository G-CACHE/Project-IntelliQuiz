import React, { useEffect, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Trophy, Volume2, VolumeX } from 'lucide-react';
import {
  Hourglass, PauseCircle, MonitorPlay
} from 'lucide-react';
import { useSSE } from '../../hooks/useSSE';
import { clearSession, getProctorSession, saveProctorSession } from '../../services/sessionStorage';
import Timer from '../../components/game/Timer';
import QuestionDisplay from '../../components/game/QuestionDisplay';
import ScoreboardDisplay from '../../components/game/ScoreboardDisplay';
import RoundAnnouncementModal from '../../components/game/RoundAnnouncementModal';
import '../../styles/proctor.css';
import './HostLobby.css'; // Reuse some layout styles

const HostGame: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  
  // Get session data
  const [session] = useState(() => {
    const stored = getProctorSession();
    if (stored) return stored;
    
    const quizId = searchParams.get('quizId');
    const pin = searchParams.get('pin');
    if (quizId) {
      if (pin) {
        // Opened in a new tab — bootstrap session from URL params
        return saveProctorSession(parseInt(quizId), 'Quiz', pin);
      }
      return {
        quizId: parseInt(quizId),
        quizTitle: 'Quiz',
        proctorPin: '',
      };
    }
    return null;
  });

  // SSE connection - pass proctorPin as accessCode for authentication
  const {
    connected,
    error,
    gameState,
    participantNavigationEnabled,
    connectedTeams,
    currentQuestion,
    currentRound,
    questionNumber,
    totalQuestions,
    timeRemaining,
    timerTotalTime,
    submissions,
    rankings,
    sendCommand,
    reconnect,
  } = useSSE(
    session?.quizId || 0,
    'HOST',
    undefined,  // teamId (not used for proctor)
    session?.proctorPin  // accessCode for SSE authentication
  );
  const isClassMode = participantNavigationEnabled;

  const [showRoundAnnouncement, setShowRoundAnnouncement] = useState(false);
  const [startingRound, setStartingRound] = useState(false);
  const [isMuted, setIsMuted] = useState(false);
  const hasFiredFinalConfettiRef = useRef(false);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  // Redirect to login if no session
  useEffect(() => {
    if (!session) {
      navigate('/');
    }
  }, [session, navigate]);

  // Audio Synchronization Logic
  useEffect(() => {
    const audio = new Audio('/host-lobby.mp3');
    audio.loop = true;
    audio.muted = isMuted;
    audioRef.current = audio;

    return () => {
      audio.pause();
      audioRef.current = null;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (audioRef.current) {
      audioRef.current.muted = isMuted;
    }
  }, [isMuted]);

  useEffect(() => {
    if (!audioRef.current) return;

    const shouldPlay = [
      'LOBBY', 
      'BUFFER', 
      'SCOREBOARD', 
      'ROUND_SUMMARY', 
      'FINAL_RESULTS'
    ].includes(gameState);

    const handleAudio = async () => {
      try {
        if (shouldPlay) {
          if (audioRef.current?.paused) {
            await audioRef.current.play();
          }
        } else {
          audioRef.current?.pause();
        }
      } catch (err) {
        console.log('Audio control failed:', err);
      }
    };

    handleAudio();
  }, [gameState]);

  // Show round announcement when BUFFER state is received
  useEffect(() => {
    if (gameState === 'BUFFER' && currentRound) {
      setShowRoundAnnouncement(true);
      return;
    }
    setShowRoundAnnouncement(false);
    setStartingRound(false);
  }, [gameState, currentRound]);

  useEffect(() => {
    if (gameState !== 'FINAL_RESULTS' || hasFiredFinalConfettiRef.current) return;
    hasFiredFinalConfettiRef.current = true;
  }, [gameState]);

  if (!session) return null;

  // Command handlers
  const handlePause = () => sendCommand({ type: 'PAUSE' });
  const handleResume = () => sendCommand({ type: 'RESUME' });
  const handleViewLeaderboard = () => sendCommand({ type: 'VIEW_LEADERBOARD' });
  const handleNextQuestion = () => sendCommand({ type: 'NEXT_QUESTION' });
  const handleEndQuiz = () => sendCommand({ type: 'END_QUIZ' });
  const handleOpenProctorMonitor = () => {
    // When the quiz is finished, the proctor dashboard redirects to /host/game anyway.
    // Open /host/game directly so the new tab lands on the final results view.
    if (gameState === 'FINAL_RESULTS') {
      const params = new URLSearchParams();
      if (session?.quizId) params.set('quizId', String(session.quizId));
      if (session?.proctorPin) params.set('pin', session.proctorPin);
      window.open(`/host/game?${params.toString()}`, '_blank', 'noopener,noreferrer');
      return;
    }
    const params = new URLSearchParams();
    if (session?.quizId) params.set('quizId', String(session.quizId));
    if (session?.proctorPin) params.set('pin', session.proctorPin);
    window.open(`/proctor/dashboard?${params.toString()}`, '_blank', 'noopener,noreferrer');
  };
  const handleExitHome = () => {
    clearSession();
    navigate('/');
  };

  const handleStartRoundFromModal = async () => {
    if (startingRound || gameState !== 'BUFFER') return;
    setStartingRound(true);
    try {
      await sendCommand({ type: 'NEXT_QUESTION' });
    } finally {
      setStartingRound(false);
    }
  };
  
  const isLastQuestion = totalQuestions > 0 && questionNumber >= totalQuestions;
  const gamePhaseLabel = gameState.replace(/_/g, ' ');
  const submittedTeamsCount = new Set(
    submissions
      .map((s) => Number(s?.teamId ?? s?.id))
      .filter((id) => Number.isFinite(id) && id > 0)
  ).size;

  // Render control buttons based on game state
  const renderControls = () => {
    if (
      isClassMode &&
      (gameState === 'FINAL_RESULTS' || (timerTotalTime > 0 && timeRemaining <= 0)) &&
      gameState !== 'BUFFER' &&
      gameState !== 'LOBBY'
    ) {
      return (
        <button
          onClick={handleExitHome}
          className="proctor-btn-primary proctor-btn-large"
        >
          Go Home
        </button>
      );
    }

    switch (gameState) {
      case 'ACTIVE':
      case 'QUESTION':
        return (
          <div className="proctor-actions">
            <button
              onClick={handlePause}
              disabled={!connected}
              className="proctor-btn-warning proctor-btn-large"
            >
              Pause Quiz
            </button>
            <p className="proctor-host-submitted-count">
              {(submittedTeamsCount || submissions.length)} team(s) submitted
            </p>
            {isClassMode && connectedTeams.length > 0 && (submittedTeamsCount || submissions.length) >= connectedTeams.length && (
              <button
                onClick={handleEndQuiz}
                disabled={!connected}
                className="proctor-btn-success proctor-btn-large"
              >
                End Quiz Early
              </button>
            )}
          </div>
        );
      
      case 'PAUSED':
        return (
          <div className="proctor-actions">
            <button
              onClick={handleResume}
              disabled={!connected}
              className="proctor-btn-success proctor-btn-large"
            >
              Resume Quiz
            </button>
          </div>
        );
      
      case 'BUFFER':
        return (
          <div className="proctor-buffer-info">
            <p>Buffer countdown in progress...</p>
            <p>Next question will start automatically</p>
          </div>
        );
      
      case 'GRADING':
        return (
          <div className="proctor-buffer-info">
            <p>Grading answers...</p>
          </div>
        );
      
      case 'REVEAL':
      case 'ANSWER_REVEAL':
        if (isLastQuestion) {
          return (
            <div className="proctor-actions">
              <button
                onClick={handleEndQuiz}
                disabled={!connected}
                className="proctor-btn-primary proctor-btn-large"
              >
                View Result
              </button>
            </div>
          );
        }
        return (
          <div className="proctor-actions">
            <button
              onClick={handleViewLeaderboard}
              disabled={!connected}
              className="proctor-btn-primary proctor-btn-large"
            >
              View Leaderboard
            </button>
            <button
              onClick={handleNextQuestion}
              disabled={!connected}
              className="proctor-btn-success proctor-btn-large"
            >
              Next Question
            </button>
          </div>
        );
      
      case 'ROUND_SUMMARY':
      case 'SCOREBOARD':
        if (isClassMode) {
          return (
            <div className="proctor-buffer-info">
              <p>Class session summary is displayed.</p>
            </div>
          );
        }
        if (isLastQuestion) {
          return (
            <div className="proctor-buffer-info">
              <p>Final scoreboard ready.</p>
            </div>
          );
        }
        return (
          <div className="proctor-actions">
            <button
              onClick={handleNextQuestion}
              disabled={!connected}
              className="proctor-btn-success proctor-btn-large"
            >
              Next Question
            </button>
            <button
              onClick={handleEndQuiz}
              disabled={!connected}
              className="proctor-btn-danger proctor-btn-large"
            >
              End Quiz
            </button>
          </div>
        );
      
      case 'FINAL_RESULTS':
        return null;
      
      default:
        return null;
    }
  };

  // Removing the full page early return for Scoreboard/Round Summary so they render inline with the question view.

  return (
    <div className="proctor-page proctor-game-page">
      <RoundAnnouncementModal 
        isVisible={showRoundAnnouncement}
        roundName={currentRound || ''}
        message={`Get ready for ${currentRound || 'next'} questions!`}
        manualStart
        onManualStart={handleStartRoundFromModal}
        manualStartLabel={startingRound ? 'Starting...' : 'Click anywhere to start'}
      />
      {/* Sticky Header */}
      <div className="proctor-game-header">
        <div className="proctor-game-header-content">
          <div className="proctor-game-header-left">
            <p className="proctor-game-question-info">
              Question {questionNumber} of {totalQuestions}
            </p>
            <h1 className="proctor-game-title" style={{ color: 'var(--color-gold)' }}>{session.quizTitle}</h1>
          </div>
          
          <div className="proctor-game-header-right">
            {/* Connection Status */}
            <div className="header-status-tag" style={{ background: 'rgba(255,255,255,0.1)' }}>
              <span className={`status-dot ${connected ? 'status-connected' : 'status-disconnected'}`} />
              <span style={{ color: 'white', fontSize: '11px', fontWeight: 800 }}>
                {connected ? 'LIVE' : 'OFFLINE'}
              </span>
            </div>

            <button 
              className="header-icon-btn audio-toggle-btn" 
              onClick={() => setIsMuted(!isMuted)}
              title={isMuted ? "Unmute" : "Mute"}
              style={{ background: 'rgba(255,255,255,0.1)', border: 'none', color: 'white', marginRight: '12px' }}
            >
              {isMuted ? <VolumeX size={18} /> : <Volume2 size={18} />}
            </button>

            <button
              onClick={gameState !== 'FINAL_RESULTS' ? handleOpenProctorMonitor : undefined}
              className={`proctor-btn proctor-host-monitor-btn${gameState === 'FINAL_RESULTS' ? ' proctor-host-monitor-btn--disabled' : ''}`}
              disabled={gameState === 'FINAL_RESULTS'}
              title={gameState === 'FINAL_RESULTS' ? 'Only available while the quiz is running' : 'Open proctor monitor'}
            >
              Monitor
            </button>
            
            {/* Timer */}
            {(gameState === 'QUESTION' || gameState === 'PAUSED') && !isClassMode && (
              <div className="proctor-timer-container">
                <Timer 
                  timeRemaining={timeRemaining} 
                  totalTime={isClassMode ? (timerTotalTime || 1) : (currentQuestion?.timeLimit || 30)}
                  displayMode={isClassMode ? 'clock' : 'seconds'}
                  showProgress={false}
                />
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Error Banner */}
      {error && (
        <div className="proctor-error-banner">
          <div className="proctor-error-content">
            <p>{error}</p>
            <button onClick={reconnect} className="proctor-btn-danger proctor-btn-small">
              Reconnect
            </button>
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="proctor-game-content">
        <div className="proctor-container">
          <section className="proctor-host-stage">
            <div className="proctor-host-stage-header">
              <span className="proctor-badge proctor-badge-primary">{gamePhaseLabel}</span>
              <p>
                {isClassMode
                  ? 'Class mode session is synchronized across participants.'
                  : 'Audience mode is live. Controls and reveals are managed from this panel.'}
              </p>
            </div>

          {/* ACTIVE/QUESTION State */}
          {(gameState === 'ACTIVE' || gameState === 'QUESTION') && currentQuestion && !isClassMode && (
            <QuestionDisplay
              question={currentQuestion}
              questionNumber={questionNumber}
              totalQuestions={totalQuestions}
              disabled={true}
            />
          )}

          {(gameState === 'ACTIVE' || gameState === 'QUESTION') && !currentQuestion && !isClassMode && (
            <div className="proctor-host-state-panel proctor-host-state-panel-neutral">
              <MonitorPlay size={48} className="proctor-host-state-icon" style={{ color: 'var(--color-gold)' }} />
              <h2 className="proctor-buffer-title">
                Live Audience View
              </h2>
              <p className="proctor-host-panel-subtitle">
                Syncing question payload...
              </p>
              <div className="proctor-host-timer-shell">
                <Timer
                  timeRemaining={timeRemaining}
                  totalTime={timerTotalTime || 1}
                  displayMode="seconds"
                  large
                />
              </div>
            </div>
          )}

          {(gameState === 'ACTIVE' || gameState === 'QUESTION') && isClassMode && (
            <div className="proctor-host-state-panel proctor-host-state-panel-neutral">
              <h2 className="proctor-buffer-title">Class Session In Progress</h2>
              <p className="proctor-host-panel-subtitle">The clock below is synced for all participants.</p>
              <div className="proctor-host-timer-shell">
                <Timer
                  timeRemaining={timeRemaining}
                  totalTime={timerTotalTime || 1}
                  displayMode="clock"
                  large
                />
              </div>
            </div>
          )}

          {/* BUFFER State */}
          {gameState === 'BUFFER' && (
            <div className="proctor-host-state-panel proctor-host-state-panel-buffer">
              <h2 className="proctor-buffer-title">Get Ready!</h2>
              <p className="proctor-host-panel-subtitle">Next question starting soon...</p>

              <div className="proctor-host-countdown-value">
                {timeRemaining > 0 ? timeRemaining : '...'}
              </div>

              <div className="proctor-host-progress-shell">
                <div
                  className="proctor-host-progress-fill"
                  style={{ width: `${(timeRemaining / 10) * 100}%` }}
                />
              </div>
            </div>
          )}

          {/* GRADING State */}
          {gameState === 'GRADING' && (
            <div className="proctor-host-state-panel proctor-host-state-panel-neutral">
              <Hourglass size={48} className="proctor-host-state-icon" style={{ color: 'var(--color-gold)' }} />
              <h2 className="proctor-buffer-title">Time&apos;s Up!</h2>
              <p className="proctor-host-panel-subtitle">Grading answers...</p>
            </div>
          )}

          {/* REVEAL/ANSWER_REVEAL State */}
          {(gameState === 'REVEAL' || gameState === 'ANSWER_REVEAL') && currentQuestion && (
            <div>
              <QuestionDisplay
                question={currentQuestion}
                questionNumber={questionNumber}
                totalQuestions={totalQuestions}
                correctAnswer={currentQuestion.correctAnswer}
                showCorrectAnswer={gameState === 'REVEAL' || gameState === 'ANSWER_REVEAL'}
                disabled={true}
              />
              
              {currentQuestion.correctAnswer && (
                <div className="proctor-correct-answer">
                  {currentQuestion.type === 'IDENTIFICATION' ? (
                    <>
                      <p style={{ marginBottom: 4 }}>Accepted Answers:</p>
                      {currentQuestion.correctAnswer.split('\n').filter(Boolean).map((ans, i) => (
                        <p key={i} style={{ margin: '2px 0', fontWeight: 700 }}>{ans}</p>
                      ))}
                    </>
                  ) : (
                    <p>Correct Answer: {currentQuestion.correctAnswer}</p>
                  )}
                </div>
              )}
            </div>
          )}

          {/* SCOREBOARD / ROUND_SUMMARY — full leaderboard, question hidden */}
          {(gameState === 'SCOREBOARD' || gameState === 'ROUND_SUMMARY') && (
            <div style={{ padding: '0 8px' }}>
              <ScoreboardDisplay rankings={rankings} isFinal={false} />
            </div>
          )}

          {/* PAUSED State */}
          {gameState === 'PAUSED' && (
            <div className="proctor-host-state-panel proctor-host-state-panel-neutral">
              <PauseCircle size={48} className="proctor-host-state-icon" style={{ color: 'var(--color-gold)' }} />
              <h2 className="proctor-buffer-title">Quiz Paused</h2>
              <p className="proctor-host-panel-subtitle">
                The timer has been paused. Click Resume to continue.
              </p>
              {currentQuestion && (
                <p className="proctor-host-panel-meta">
                  Question {questionNumber} of {totalQuestions} • {timeRemaining}s remaining
                </p>
              )}
            </div>
          )}


          </section>

          {/* FINAL_RESULTS / ENDED State */}
          {gameState === 'FINAL_RESULTS' && (
            <div className="proctor-host-final-stage">
              <div className="proctor-host-final-banner">
                <div className="proctor-host-final-icon" aria-hidden="true">
                  <Trophy className="proctor-host-final-icon-main" />
                </div>
                <h2 className="proctor-host-final-title">Quiz Complete</h2>
                <div className="proctor-host-final-metrics">
                  <div className="proctor-host-final-metric">
                    <span>Teams</span>
                    <strong>{rankings.length}</strong>
                  </div>
                  <div className="proctor-host-final-metric">
                    <span>Winning Score</span>
                    <strong>{rankings[0]?.score ?? 0}</strong>
                  </div>
                </div>
              </div>

              <ScoreboardDisplay
                rankings={rankings}
                isFinal={true}
                maxVisibleRows={10}
              />

              <div className="proctor-host-final-actions">
                <button
                  onClick={handleExitHome}
                  className="proctor-btn-primary proctor-btn-large proctor-home-action"
                >
                  Go Home
                </button>
              </div>
            </div>
          )}

          {/* Controls */}
          {gameState !== 'FINAL_RESULTS' && (
            <div className="proctor-game-controls">
              <div className="proctor-controls-shell">
                <div className="proctor-controls-stats">
                  <div className="proctor-controls-stat">
                    <div>
                      <span className="proctor-controls-stat-label">Players Online</span>
                      <strong className="proctor-controls-stat-value">{connectedTeams.length}</strong>
                    </div>
                  </div>
                  <div className="proctor-controls-stat">
                    <div>
                      <span className="proctor-controls-stat-label">Phase</span>
                      <strong className="proctor-controls-stat-value">{gamePhaseLabel}</strong>
                    </div>
                  </div>
                  <div className="proctor-controls-stat">
                    <div>
                      <span className="proctor-controls-stat-label">Submissions</span>
                      <strong className="proctor-controls-stat-value">{submittedTeamsCount || submissions.length}</strong>
                    </div>
                  </div>
                </div>
                {renderControls()}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default HostGame;