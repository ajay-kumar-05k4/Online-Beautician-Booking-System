import React from "react";
import ReactDOM from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import { CssBaseline, ThemeProvider, createTheme } from "@mui/material";
import { AuthProvider } from "./auth";
import App from "./App";
import "./index.css";

const theme = createTheme({
  palette: {
    primary: { main: "#8b5cf6" },
    secondary: { main: "#ec4899" },
    background: { default: "#faf7ff", paper: "#ffffff" },
  },
  shape: { borderRadius: 16 },
  typography: { fontFamily: '"Inter", "Roboto", Arial, sans-serif' },
});

ReactDOM.createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <BrowserRouter>
      <ThemeProvider theme={theme}>
        <CssBaseline />
        <AuthProvider>
          <App />
        </AuthProvider>
      </ThemeProvider>
    </BrowserRouter>
  </React.StrictMode>,
);
