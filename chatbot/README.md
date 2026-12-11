# README

## Runtime scope

The premise-consultation chatbot used by the main frontend now runs from
`../backend/chatbot` as a Java/Spring AI service with the `chatbot` Spring
profile. See the repository-root README for its environment variables and
local/deployment instructions. The Python source and Dockerfile in this directory are retained for SmartDocs
document-ingestion and legacy Django routes (including its old chat API). That
Python app is not started by the backend launcher or used by the frontend
chatbot proxy; running it manually can still expose its old routes.

The Python setup below applies only to the retained SmartDocs utilities.

## Installation

1. Create virtual environment using python/python3:
   python3 -m venv ./.venv

2. Using Virtual environment:
    - `Window`: ./.venv/Scripts/active
    - `Linux`: source ./.venv/bin/activate

3. Install requirement packages by `requirements/dev.txt` on both frontend and backend folders:
    - `frontend`: pip install -r frontend/requirements/dev.txt
    - `backend` : pip install -r backend/requirements/dev.txt

## Run code

    - `frontend` : python3 -m shiny run --app-dir  frontend --reload
    - `test file`: python3 -m frontend.tests.{file name}

### NOTE

    - You also need to install conda + faiss-gpu for vectordb (read: `https://faiss.ai/index.html` for details)
    - Replace path on files test to real path on your device
    - read file .env.example and create your own file !
    