# IncidentIQ AI

A full-stack incident management dashboard that helps teams track incidents, investigate possible causes, and share progress with customers.

## Features

- Create, view, edit, and delete incidents
- Search incidents by title or description
- Filter by status and severity
- Sort and paginate incident results
- Generate AI-assisted root-cause hypotheses using incident details and similar past cases
- Chat about an incident using its recorded details and team updates

## Tech Stack

- **Frontend:** React, Vite
- **Backend:** Java, Spring Boot, Spring AI
- **Databases:** MySQL, PostgreSQL, pgvector
- **Local AI:** Ollama

## Project Structure

- `incidentiq-frontend/` - React dashboard
- `incidentiq-backend/` - Spring Boot REST API

## Run Locally

You need Java, Node.js/npm, MySQL, PostgreSQL with the `vector` extension, and Ollama installed. Configure your local database credentials and AI model settings before starting the backend. Keep passwords and API keys out of GitHub.

Start the backend in one terminal:

```powershell
cd incidentiq-backend
.\mvnw.cmd spring-boot:run
