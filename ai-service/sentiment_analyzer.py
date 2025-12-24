"""
Sentiment Analyzer Module
Analyzes email sentiment: Positive, Negative, or Neutral
Uses keyword-based approach with VADER-like scoring
"""

import re
from typing import Tuple, Dict

class SentimentAnalyzer:
    """
    Email sentiment analyzer using keyword-based approach
    Returns sentiment classification: POSITIVE, NEGATIVE, or NEUTRAL
    """
    
    # Positive words with weights
    POSITIVE_WORDS = {
        # Greetings & Thanks
        "thank": 1.0,
        "thanks": 1.0,
        "thankful": 1.5,
        "appreciate": 1.5,
        "grateful": 1.5,
        "gratitude": 1.5,
        
        # Happy emotions
        "happy": 1.5,
        "glad": 1.2,
        "pleased": 1.2,
        "delighted": 1.5,
        "excited": 1.5,
        "thrilled": 1.8,
        "amazing": 1.8,
        "wonderful": 1.8,
        "fantastic": 1.8,
        "excellent": 1.5,
        "great": 1.2,
        "good": 0.8,
        "nice": 0.8,
        "lovely": 1.2,
        "beautiful": 1.2,
        "awesome": 1.5,
        "perfect": 1.5,
        "outstanding": 1.8,
        "brilliant": 1.5,
        
        # Success
        "congratulations": 1.5,
        "congrats": 1.5,
        "success": 1.2,
        "successful": 1.2,
        "achievement": 1.2,
        "accomplished": 1.2,
        "well done": 1.5,
        "impressive": 1.2,
        
        # Agreement & Support
        "agree": 0.8,
        "agreed": 0.8,
        "support": 0.8,
        "approve": 1.0,
        "approved": 1.0,
        "accepted": 1.0,
        "welcome": 1.0,
        
        # Love & Care
        "love": 1.5,
        "care": 0.8,
        "kind": 1.0,
        "kindly": 0.5,  # Often used formally
        "helpful": 1.0,
        "friendly": 1.0,
        
        # Hope & Positivity
        "hope": 0.8,
        "hopefully": 0.8,
        "looking forward": 1.0,
        "best wishes": 1.2,
        "best regards": 0.5,
        "warm regards": 0.8,
        
        # Satisfaction
        "satisfied": 1.2,
        "enjoy": 1.0,
        "enjoyed": 1.0,
        "pleasure": 1.0,
        "comfortable": 0.8,
        
        # Positive emojis (common text representations)
        ":)": 1.0,
        ":-)": 1.0,
        ":D": 1.5,
        "😊": 1.5,
        "😀": 1.5,
        "👍": 1.2,
        "❤": 1.5,
        "🎉": 1.5,
    }
    
    # Negative words with weights
    NEGATIVE_WORDS = {
        # Anger & Frustration
        "angry": 2.0,
        "furious": 2.5,
        "frustrated": 1.8,
        "frustrating": 1.8,
        "annoyed": 1.5,
        "annoying": 1.5,
        "irritated": 1.5,
        "irritating": 1.5,
        "mad": 1.5,
        "outraged": 2.5,
        
        # Disappointment
        "disappointed": 1.8,
        "disappointing": 1.8,
        "disappointment": 1.8,
        "upset": 1.5,
        "unhappy": 1.5,
        "dissatisfied": 1.8,
        "unsatisfied": 1.5,
        "let down": 1.5,
        
        # Sadness
        "sad": 1.5,
        "sorry": 0.8,  # Can be polite
        "regret": 1.2,
        "unfortunately": 1.0,
        "unfortunate": 1.2,
        
        # Problems
        "problem": 1.0,
        "issue": 0.8,
        "trouble": 1.0,
        "difficult": 0.8,
        "difficulty": 0.8,
        "fail": 1.5,
        "failed": 1.5,
        "failure": 1.8,
        "error": 1.0,
        "mistake": 1.0,
        "wrong": 1.0,
        "broken": 1.2,
        "bug": 0.8,
        
        # Complaints
        "complain": 1.5,
        "complaint": 1.5,
        "poor": 1.2,
        "terrible": 2.0,
        "horrible": 2.0,
        "awful": 2.0,
        "bad": 1.2,
        "worst": 2.0,
        "hate": 2.0,
        "dislike": 1.2,
        "unacceptable": 2.0,
        "ridiculous": 1.8,
        
        # Urgency & Stress
        "urgent": 1.0,
        "emergency": 1.5,
        "critical": 1.0,
        "asap": 0.8,
        "immediately": 0.8,
        
        # Rejection
        "reject": 1.5,
        "rejected": 1.8,
        "decline": 1.2,
        "declined": 1.5,
        "deny": 1.2,
        "denied": 1.5,
        "cancel": 1.0,
        "cancelled": 1.2,
        "canceled": 1.2,
        
        # Negative states
        "worried": 1.2,
        "concerned": 0.8,
        "anxious": 1.2,
        "stressed": 1.2,
        "confused": 0.8,
        "lost": 0.8,
        "stuck": 0.8,
        
        # Negative emojis
        ":(": 1.0,
        ":-(": 1.0,
        "😢": 1.5,
        "😠": 2.0,
        "😡": 2.0,
        "👎": 1.2,
        "😞": 1.5,
    }
    
    # Intensifiers that boost sentiment scores
    INTENSIFIERS = {
        "very": 1.5,
        "really": 1.4,
        "extremely": 1.8,
        "absolutely": 1.7,
        "completely": 1.5,
        "totally": 1.5,
        "incredibly": 1.6,
        "highly": 1.4,
        "so": 1.3,
        "too": 1.2,
        "quite": 1.2,
    }
    
    # Negators that flip sentiment
    NEGATORS = {
        "not", "no", "never", "neither", "nobody", "nothing",
        "nowhere", "none", "isn't", "aren't", "wasn't", "weren't",
        "don't", "doesn't", "didn't", "won't", "wouldn't", "couldn't",
        "shouldn't", "can't", "cannot", "hardly", "barely", "rarely"
    }
    
    def __init__(self):
        pass
    
    def _preprocess(self, text: str) -> str:
        """Preprocess text for analysis"""
        # Convert to lowercase
        text = text.lower()
        # Keep some punctuation for emoticons
        return text
    
    def _tokenize(self, text: str) -> list:
        """Simple tokenization"""
        # Split by whitespace and common punctuation
        tokens = re.findall(r'\b\w+\b|[:;]\)|[:;]\(|:\-\)|:\-\(|[😊😀😢😠😡👍👎❤🎉😞]', text.lower())
        return tokens
    
    def analyze(self, text: str) -> Tuple[str, float, Dict]:
        """
        Analyze sentiment of text
        
        Args:
            text: Text to analyze
            
        Returns:
            Tuple of (sentiment, score, details)
            - sentiment: "POSITIVE", "NEGATIVE", or "NEUTRAL"
            - score: -1.0 to 1.0 (negative to positive)
            - details: Dictionary with breakdown
        """
        text_lower = self._preprocess(text)
        tokens = self._tokenize(text_lower)
        
        positive_score = 0.0
        negative_score = 0.0
        positive_words_found = []
        negative_words_found = []
        
        # Check for multi-word phrases first
        for phrase, weight in self.POSITIVE_WORDS.items():
            if ' ' in phrase and phrase in text_lower:
                positive_score += weight
                positive_words_found.append(phrase)
        
        for phrase, weight in self.NEGATIVE_WORDS.items():
            if ' ' in phrase and phrase in text_lower:
                negative_score += weight
                negative_words_found.append(phrase)
        
        # Check individual words
        negation_active = False
        intensifier_multiplier = 1.0
        
        for i, token in enumerate(tokens):
            # Check for negators
            if token in self.NEGATORS:
                negation_active = True
                continue
            
            # Check for intensifiers
            if token in self.INTENSIFIERS:
                intensifier_multiplier = self.INTENSIFIERS[token]
                continue
            
            # Check positive words
            if token in self.POSITIVE_WORDS and token not in positive_words_found:
                weight = self.POSITIVE_WORDS[token] * intensifier_multiplier
                if negation_active:
                    negative_score += weight * 0.5  # Negated positive becomes mildly negative
                    negative_words_found.append(f"not {token}")
                else:
                    positive_score += weight
                    positive_words_found.append(token)
                negation_active = False
                intensifier_multiplier = 1.0
            
            # Check negative words
            elif token in self.NEGATIVE_WORDS and token not in negative_words_found:
                weight = self.NEGATIVE_WORDS[token] * intensifier_multiplier
                if negation_active:
                    positive_score += weight * 0.5  # Negated negative becomes mildly positive
                    positive_words_found.append(f"not {token}")
                else:
                    negative_score += weight
                    negative_words_found.append(token)
                negation_active = False
                intensifier_multiplier = 1.0
            else:
                # Reset after 2 tokens without match
                if i > 0:
                    negation_active = False
                    intensifier_multiplier = 1.0
        
        # Calculate compound score (-1 to 1)
        total_score = positive_score - negative_score
        
        # Normalize score to -1 to 1 range
        max_possible = max(positive_score + negative_score, 1)
        normalized_score = total_score / max_possible
        normalized_score = max(-1.0, min(1.0, normalized_score))
        
        # Determine sentiment label
        if normalized_score >= 0.2:
            sentiment = "POSITIVE"
        elif normalized_score <= -0.2:
            sentiment = "NEGATIVE"
        else:
            sentiment = "NEUTRAL"
        
        # Calculate confidence (0 to 1)
        confidence = min(abs(normalized_score) + 0.3, 1.0)
        
        details = {
            "positiveScore": round(positive_score, 2),
            "negativeScore": round(negative_score, 2),
            "positiveWords": positive_words_found[:5],  # Top 5
            "negativeWords": negative_words_found[:5],  # Top 5
            "confidence": round(confidence, 2)
        }
        
        return sentiment, round(normalized_score, 3), details
    
    def get_emoji(self, sentiment: str) -> str:
        """Get emoji for sentiment"""
        emojis = {
            "POSITIVE": "😊",
            "NEGATIVE": "😞",
            "NEUTRAL": "😐"
        }
        return emojis.get(sentiment, "😐")


if __name__ == "__main__":
    # Test the analyzer
    analyzer = SentimentAnalyzer()
    
    test_emails = [
        "Thank you so much for your help! I really appreciate it. You're amazing!",
        "I am very disappointed with your service. This is unacceptable and frustrating.",
        "Please find the attached report for your review.",
        "I'm sorry but I have to decline your offer. Unfortunately, we cannot proceed.",
        "Great job on the presentation! The team was very impressed!",
        "This is terrible! I want a refund immediately. Worst experience ever!",
        "Hi, can we schedule a meeting for tomorrow at 2pm?",
        "I hope you're doing well. Looking forward to our collaboration!",
    ]
    
    print("\n" + "="*60)
    print("SENTIMENT ANALYSIS TEST")
    print("="*60)
    
    for email in test_emails:
        sentiment, score, details = analyzer.analyze(email)
        emoji = analyzer.get_emoji(sentiment)
        print(f"\n{emoji} {sentiment} (Score: {score:+.2f})")
        print(f"   Email: {email[:60]}...")
        print(f"   Positive words: {details['positiveWords']}")
        print(f"   Negative words: {details['negativeWords']}")
