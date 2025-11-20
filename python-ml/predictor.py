# Required Libraries: flask, scikit-learn, pandas
from flask import Flask, jsonify, request
import pandas as pd
from sklearn.linear_model import LinearRegression
import numpy as np

app = Flask(__name__)
# Mock model storage (In a real app, this would be loaded from model.pkl)
model = None

def train_mock_model():
    """Trains a simple mock linear regression model based on dummy data."""
    print("Training mock model...")
    
    # Subject indices: Physics=0, Chemistry=1, Math=2
    # X: [Previous Marks Avg, Study Hours, Subject Index]
    # Y: Next Mark
    data = {
        'avg_marks': [70, 80, 65, 90, 75, 88, 95, 60],
        'study_hours': [5, 10, 3, 15, 8, 12, 18, 2],
        'subject_index': [0, 1, 2, 0, 1, 2, 0, 1],
        'next_mark': [75, 82, 70, 92, 78, 90, 98, 65]
    }
    df = pd.DataFrame(data)
    
    X = df[['avg_marks', 'study_hours', 'subject_index']]
    y = df['next_mark']
    
    global model
    model = LinearRegression()
    model.fit(X, y)
    print("Mock model trained and ready.")

# Train the model on startup
train_mock_model()


@app.route('/predict', methods=['GET'])
def predict():
    """
    API endpoint to predict marks for a student.
    Receives 'name' query parameter from the Java backend.
    """
    student_name = request.args.get('name', 'Unknown Student')
    
    # 1. Simulate fetching historical data for the student (for a real ML model)
    # For this mock, we just use fixed inputs based on the name hash for variation.
    np.random.seed(hash(student_name) % 10) # Seed based on name for stable mock results
    avg_marks = np.random.randint(65, 85)
    study_hours = np.random.randint(5, 15)
    
    # 2. Define subjects and create prediction inputs
    subjects = [
        {'name': 'Quantum Physics', 'index': 0},
        {'name': 'Thermodynamics', 'index': 1},
        {'name': 'Integral Calculus', 'index': 2},
    ]
    
    input_data = []
    for sub in subjects:
        input_data.append([avg_marks, study_hours, sub['index']])

    # 3. Predict marks using the trained model
    if model:
        prediction_inputs = np.array(input_data)
        predicted_marks_raw = model.predict(prediction_inputs)
        
        predictions = []
        for i, sub in enumerate(subjects):
            # Round and clamp predicted mark between 60 and 100
            predicted_mark = int(np.clip(predicted_marks_raw[i], 60, 100))
            predictions.append({
                'subject': sub['name'],
                'predictedMark': predicted_mark
            })
    else:
        # Fallback if model failed to load
        predictions = [
            {'subject': 'Error', 'predictedMark': 0}
        ]
        
    response = {
        'studentName': student_name,
        'predictions': predictions
    }
    
    return jsonify(response)

if __name__ == '__main__':
    # Run the Flask app on port 5000
    app.run(debug=True, port=5000)