import { Component } from "react";
import { Alert, AlertTitle, Button } from "@mui/material";

/** Shows a recoverable message instead of a blank page if a component crashes. */
export default class ErrorBoundary extends Component {
  state = { error: null };

  static getDerivedStateFromError(error) {
    return { error };
  }

  componentDidCatch(error, info) {
    console.error("Dashboard crashed", error, info.componentStack);
  }

  render() {
    if (this.state.error) {
      return (
        <Alert
          severity="error"
          action={
            <Button color="inherit" size="small" onClick={() => window.location.reload()}>
              Reload
            </Button>
          }
        >
          <AlertTitle>Something went wrong</AlertTitle>
          {this.state.error.message}
        </Alert>
      );
    }
    return this.props.children;
  }
}
