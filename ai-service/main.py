"""
AI Spam Detection Service
FastAPI application for detecting spam emails using Naive Bayes classifier
"""

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import Optional
import joblib
import os
import numpy as np

from spam_detector import SpamDetector

# Initialize FastAPI app
app = FastAPI(
    title="Email Spam Detection API",
    description="AI-powered spam detection service using Naive Bayes and TF-IDF",
    version="1.0.0"
)

# CORS configuration
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5173", "http://localhost:8080", "http://localhost:3000"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Initialize spam detector
detector = SpamDetector()

# Request/Response models
class SpamCheckRequest(BaseModel):
    subject: str
    body: str

class SpamCheckResponse(BaseModel):
    isSpam: bool
    spamScore: float
    confidence: float

class TrainRequest(BaseModel):
    data: list[dict]  # List of {"text": "...", "label": 0/1}

class TrainResponse(BaseModel):
    message: str
    samplesProcessed: int
    accuracy: float

class MetricsResponse(BaseModel):
    accuracy: float
    precision: float
    recall: float
    f1Score: float
    totalTrainingSamples: int


@app.get("/health")
async def health_check():
    """Health check endpoint"""
    return {"status": "healthy", "model_loaded": detector.is_model_loaded()}


@app.post("/api/spam/check", response_model=SpamCheckResponse)
async def check_spam(request: SpamCheckRequest):
    """
    Check if an email is spam
    
    - **subject**: Email subject line
    - **body**: Email body content
    
    Returns spam classification with confidence score
    """
    try:
        # Combine subject and body for analysis
        text = f"{request.subject} {request.body}"
        
        # Get prediction
        is_spam, spam_score, confidence = detector.predict(text)
        
        return SpamCheckResponse(
            isSpam=is_spam,
            spamScore=spam_score,
            confidence=confidence
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Prediction error: {str(e)}")


@app.post("/api/spam/train", response_model=TrainResponse)
async def train_model(request: TrainRequest):
    """
    Train/retrain the spam detection model with new data
    
    - **data**: List of training samples with text and label (0=ham, 1=spam)
    """
    try:
        if len(request.data) < 10:
            raise HTTPException(status_code=400, detail="Need at least 10 samples for training")
        
        texts = [item.get("text", "") for item in request.data]
        labels = [item.get("label", 0) for item in request.data]
        
        accuracy = detector.train(texts, labels)
        
        return TrainResponse(
            message="Model trained successfully",
            samplesProcessed=len(texts),
            accuracy=accuracy
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Training error: {str(e)}")


@app.get("/api/spam/metrics", response_model=MetricsResponse)
async def get_metrics():
    """Get current model performance metrics"""
    try:
        metrics = detector.get_metrics()
        return MetricsResponse(**metrics)
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Error getting metrics: {str(e)}")


@app.post("/api/spam/retrain")
async def retrain_with_default_data():
    """Retrain model with default training data"""
    try:
        detector.train_with_default_data()
        return {"message": "Model retrained with default data", "success": True}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Retraining error: {str(e)}")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
