import { Component, type ErrorInfo, type ReactNode } from 'react'
import { Link } from 'react-router-dom'

type Props = { children: ReactNode }
type State = { failed: boolean }

export class ErrorBoundary extends Component<Props, State> {
  state: State = { failed: false }

  static getDerivedStateFromError(): State {
    return { failed: true }
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Frontend rendering error', error, info.componentStack)
  }

  render() {
    if (this.state.failed) {
      return <main className="fatal-error">
        <p className="eyebrow">Something went wrong</p>
        <h1>We could not load this view.</h1>
        <p>Try returning to the dashboard. Your work has not been changed.</p>
        <Link className="button button-danger" to="/dashboard" onClick={() => this.setState({ failed: false })}>Back to dashboard</Link>
      </main>
    }
    return this.props.children
  }
}
