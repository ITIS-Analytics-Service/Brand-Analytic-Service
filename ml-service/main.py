from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from transformers import pipeline
import torch

app = FastAPI(title="ML Sentiment Service", version="1.0.0")

# blanchefort/rubert-base-cased-sentiment — тернарная классификация
MODEL_NAME = "blanchefort/rubert-base-cased-sentiment"
sentiment_pipeline = pipeline(
    "text-classification",
    model=MODEL_NAME,
    tokenizer=MODEL_NAME,
    device=0 if torch.cuda.is_available() else -1,
    truncation=True,
    max_length=512,
)

LABEL_MAP = {
    "LABEL_0": "NEUTRAL",
    "LABEL_1": "POSITIVE",
    "LABEL_2": "NEGATIVE",
    "NEGATIVE": "NEGATIVE",
    "NEUTRAL": "NEUTRAL",
    "POSITIVE": "POSITIVE",
}


class PredictRequest(BaseModel):
    text: str


class PredictResponse(BaseModel):
    label: str          # POSITIVE | NEGATIVE | NEUTRAL
    score: float        # уверенность 0..1
    modelVersion: str


@app.post("/predict", response_model=PredictResponse)
def predict(request: PredictRequest):
    text = (request.text or "").strip()
    if not text:
        raise HTTPException(status_code=400, detail="text is empty")

    try:
        result = sentiment_pipeline(text)[0]
    except Exception as exc:
        raise HTTPException(status_code=503, detail=f"inference failed: {exc}")

    raw_label = result["label"].upper()
    label = LABEL_MAP.get(raw_label)
    if label is None:
        raise HTTPException(
            status_code=502,
            detail=f"unexpected model label: {raw_label}",
        )

    return PredictResponse(
        label=label,
        score=float(result["score"]),
        modelVersion=MODEL_NAME,
    )


@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL_NAME}
