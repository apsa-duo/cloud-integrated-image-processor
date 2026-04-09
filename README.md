# 🌌 PixelCloud Stream

![Version](https://img.shields.io/badge/version-v1.0.0-blue.svg)
![Status](https://img.shields.io/badge/status-Maintained-success.svg)
![Scala](https://img.shields.io/badge/scala-native-red.svg)
![Python](https://img.shields.io/badge/python-flask-blue.svg)

**PixelCloud Stream** is an elite, hybrid software solution combining rigorous functional data processing with accessible cloud-native visualization. 

## 🎯 The Problem it Solves
Processing large bitmap images at the byte level typically requires low-level languages and manual resource management. Furthermore, distributing analytics (such as RGB distributions) from local desktop applications to cloud environments is often fragmented. **PixelCloud Stream** bridges this gap by providing a tightly coupled system: a lightning-fast Scala component that manipulates binaries natively via rigorous functional paradigms, and a Python-powered REST API that seamlessly ingests these analytical payloads for visualization in the Cloud.

---

## 🛠️ Tech Stack
This repository employs a dual-language architecture to leverage the best of both ecosystems.

* **[Scala 3 / 2]**: Core functional logic, pure recursive image transformation algorithms.
* **[Python 3 / Flask]**: Rapid API development, HTML rendering, and request handling.
* **[SQLAlchemy / PostgreSQL]**: Relational data modeling for user uploads and platform entities.
* **[Azure Web Apps]**: Production-grade cloud deployment infrastructure.

---

## ✨ Key Features
- **Functional BMP Parsing:** Custom byte-buffer handling without relying on bloated external image libraries.
- **Micro-Algorithms:** Includes implementations for image pixelation, NTSC-standard grayscale conversion, and RGB isolation filtering using pure, tail-recursive functions.
- **RESTful Integration:** Automatically streams local analytics directly to an Azure-hosted Postgre/Flask database.
- **Clean Architecture:** Strongly applied **SOLID** and **DRY** principles across the domain spanning two languages.

---

## 📂 Project Architecture

```text
PAP_PL2-main/
├── python-cloud-backend/      # Cloud Backend System (Flask & Azure)
│   ├── app.py                 # Core routing & web server initialization
│   ├── models.py              # SQLAlchemy database models & schemas
│   ├── azureproject/          # Azure cloud deployment configurations
│   ├── migrations/            # Database version tracking & schema changes
│   ├── templates/             # Jinja2 HTML templates for frontend views
│   └── static/                # Static web assets (CSS, JS, images)
├── scala-image-processor/     # Core Image Processing System
│   ├── src/
│   │   ├── CloudUploader.scala     # HTTP network module for Azure connectivity
│   │   └── ImageProcessorApp.scala # Recursion-heavy BMP transformation logic
│   └── samples/               # Input sample (.bmp) images for processing
├── .gitignore                 # Standard version control ignore list
└── README.md                  # Project documentation
```

---

## 🚀 Setup Guide

### 1. The Python Cloud Backend
1. Traverse into the backend folder:
   ```bash
   cd python-cloud-backend
   ```
2. Create and activate a virtual environment, then install dependencies:
   ```bash
   python -m venv venv
   source venv/bin/activate   # On Windows: venv\Scripts\activate
   pip install -r requirements.txt
   ```
3. Run the Flask server locally:
   ```bash
   flask run
   ```

### 2. The Scala Image Processor
1. Traverse into the processor folder:
   ```bash
   cd scala-image-processor/src
   ```
2. Compile the processing algorithm using the Scala compiler (`scalac`):
   ```bash
   scalac ImageProcessorApp.scala CloudUploader.scala
   ```
3. Run the standalone application:
   ```bash
   scala ImageProcessorApp
   ```
   *(Note: Ensure you configure the target API URL in `CloudUploader.scala` if hosting the backend locally instead of utilizing the Azure endpoint).*

---

## 🛣️ Future Roadmap
1. **Asynchronous I/O via Akka/Zio**: Upgrade the Scala parsing logic to stream chunks asynchronously to drastically reduce memory usage for massive 10GB+ bitmaps.
2. **React/Next.js Dashboard Integration**: Deprecate the Jinja templates in favor of a modern, decoupled React frontend utilizing WebSockets for real-time image analytic updates.
3. **Machine Learning Pipeline (TensorFlow integration)**: Implement Python model runners to categorize user images based on the RGB payloads extracted by the Scala application.

---

## 👥 Authors
Designed, developed and maintained by:
* **Andrea Pascual Aguilera**
* **Sergio Alonso Zarcero**

---

### Discoverability
**Suggested GitHub Tags:** `scala`, `image-processing`, `python-flask`, `azure-deployment`, `functional-programming`