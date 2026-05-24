import { Component, type ErrorInfo, type ReactNode } from 'react';

type ErrorBoundaryProps = {
  children: ReactNode;
};

type ErrorBoundaryState = {
  error: Error | null;
};

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = {
    error: null,
  };

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return { error };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('CineMind render error', error, info);
  }

  render() {
    if (this.state.error) {
      return (
        <main className="errorScreen">
          <section>
            <span className="eyebrow">Ошибка интерфейса</span>
            <h1>Экран не смог отрисоваться</h1>
            <p>{this.state.error.message}</p>
            <button type="button" className="primaryAction" onClick={() => window.location.reload()}>
              Перезагрузить
            </button>
          </section>
        </main>
      );
    }

    return this.props.children;
  }
}
