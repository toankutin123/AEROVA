import React from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import { AuthProvider } from "./shared/context/AuthContext.jsx";
import { CinematicProvider } from "./shared/context/CinematicContext.jsx";
import App from "./app/App.jsx";
import AppErrorBoundary from "./shared/components/AppErrorBoundary.jsx";
import "./shared/styles/fonts.css";
import "./shared/styles/styles.css";
import "./user/styles/auth.css";
import "./user/styles/home.css";
import "./user/styles/weather.css";
import "./user/styles/holidays.css";
import "./shared/styles/portal.css";
import "./shared/styles/journey-studio.css";
import "./shared/styles/cinematic.css";
import "./shared/styles/travel-studio.css";
import "./shared/styles/vietnamese-typography.css";
import "./shared/styles/app-recovery.css";
createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <AppErrorBoundary>
    <BrowserRouter>
      <AuthProvider>
        <CinematicProvider>
        <App />
        </CinematicProvider>
      </AuthProvider>
    </BrowserRouter>
    </AppErrorBoundary>
  </React.StrictMode>,
);
