import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';
import UniversalLogin from '../UniversalLogin';

// Mock useNavigate
const mockNavigate = vi.fn();
vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom');
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

// Mock useAuth
vi.mock('../../../contexts/AuthContext', () => ({
  useAuth: () => ({
    role: null,
    username: null,
    assignments: [],
    loading: false,
    refreshAuth: vi.fn(),
    clearAuth: vi.fn(),
  }),
}));

/**
 * Unit Tests for UniversalLogin Component
 */

const renderComponent = () => {
  return render(
    <BrowserRouter>
      <UniversalLogin />
    </BrowserRouter>
  );
};

describe('UniversalLogin Component', () => {
  beforeEach(() => {
    mockNavigate.mockClear();
    if (typeof window !== 'undefined' && typeof window.localStorage?.clear === 'function') {
      window.localStorage.clear();
    }
    if (typeof window !== 'undefined' && typeof window.sessionStorage?.clear === 'function') {
      window.sessionStorage.clear();
    }
  });

  describe('Component Rendering', () => {
    it('should render without errors', () => {
      expect(() => renderComponent()).not.toThrow();
    });

    it('should render the hero section with title', () => {
      renderComponent();

      const title = screen.getByText('IntelliQuiz');
      expect(title).toBeDefined();
      expect(title.tagName).toBe('H1');
    });

    it('should render the join quiz form with game code input and submit button', () => {
      renderComponent();

      const joinSection = screen.getByLabelText('Join Quiz');
      expect(joinSection).toBeDefined();

      const codeInput = screen.getByPlaceholderText('Game Code') as HTMLInputElement;
      expect(codeInput).toBeDefined();

      const enterButton = screen.getByRole('button', { name: 'Enter' }) as HTMLButtonElement;
      expect(enterButton).toBeDefined();
      expect(enterButton.disabled).toBe(true);
    });
  });

  describe('Interactions', () => {
    it('should sanitize and uppercase game code input and enable submit button', () => {
      renderComponent();

      const codeInput = screen.getByPlaceholderText('Game Code') as HTMLInputElement;
      const enterButton = screen.getByRole('button', { name: 'Enter' }) as HTMLButtonElement;

      fireEvent.change(codeInput, { target: { value: 'abc-123!' } });
      expect(codeInput.value).toBe('ABC-123');
      expect(enterButton.disabled).toBe(false);
    });

    it('should toggle audio mute button aria-label', () => {
      renderComponent();

      const muteBtn = screen.getByLabelText('Mute');
      fireEvent.click(muteBtn);
      expect(screen.getByLabelText('Unmute')).toBeDefined();
    });

    it('should navigate to admin portal on triple-tap of title', () => {
      renderComponent();

      const title = screen.getByText('IntelliQuiz');
      fireEvent.click(title);
      fireEvent.click(title);
      expect(mockNavigate).not.toHaveBeenCalled();

      fireEvent.click(title);
      expect(mockNavigate).toHaveBeenCalledWith('/portal');
    });
  });

  describe('Footer', () => {
    it('should display footer with correct copyright year 2026', () => {
      renderComponent();

      const footer = screen.getByText(/© 2026 IntelliQuiz/);
      expect(footer).toBeDefined();
    });
  });
});
