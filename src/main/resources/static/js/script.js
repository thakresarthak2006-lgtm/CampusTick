
// ==========================================
// campustick - Scroll Reveal Animations
// ==========================================

document.addEventListener('DOMContentLoaded', () => {

    const observerOptions = {
        threshold: 0.1,
        rootMargin: '0px 0px -50px 0px'
    };

    const revealElements = document.querySelectorAll(
        '.feature-card, .flow-step'
    );

    if ('IntersectionObserver' in window) {

        const revealObserver = new IntersectionObserver((entries) => {

            entries.forEach(entry => {

                if (entry.isIntersecting) {
                    entry.target.classList.add('revealed');
                    revealObserver.unobserve(entry.target);
                }

            });

        }, observerOptions);

        revealElements.forEach(el => {

            el.style.opacity = '0';
            el.style.transform = 'translateY(40px)';
            el.style.transition =
                'all 0.8s cubic-bezier(0.2, 0.8, 0.2, 1)';

            revealObserver.observe(el);

        });

        const styleTag = document.createElement('style');

        styleTag.textContent = `
            .revealed {
                opacity: 1 !important;
                transform: translateY(0) !important;
            }
        `;

        document.head.appendChild(styleTag);

    }

    console.log('campustick Premium Landing Page Active');

});


// ==========================================
// campustick - Voice Attendance
// ==========================================

document.addEventListener('DOMContentLoaded', function () {

    const startBtn = document.getElementById('startVoiceBtn');

    if (!startBtn) return;

    const voiceStatus = document.getElementById('voiceStatus');
    const voiceResult = document.getElementById('voiceResult');

    const studentInput = document.getElementById('studentId');
    const subjectSelect = document.getElementById('subjectId');
    const statusSelect = document.getElementById('status');
    const methodInput = document.getElementById('attendanceMethod');

    const SpeechRecognition =
        window.SpeechRecognition || window.webkitSpeechRecognition;

    if (!SpeechRecognition) {

        voiceStatus.textContent =
            'Voice recognition is not supported. Use Chrome or Edge.';

        startBtn.disabled = true;
        return;
    }

    const recognition = new SpeechRecognition();

    recognition.lang = 'en-IN';
    recognition.continuous = true;
    recognition.interimResults = true;

    let isListening = false;
    let finalTranscript = '';

    // Start and stop microphone
    startBtn.addEventListener('click', function () {

        if (!isListening) {

            finalTranscript = '';

            voiceResult.textContent = '';
            voiceStatus.textContent =
                'Listening... Speak your complete command.';

            startBtn.textContent = 'Stop Listening';

            isListening = true;

            try {
                recognition.start();
            } catch (error) {

                isListening = false;
                startBtn.textContent = '🎤 Start Voice Attendance';

                voiceStatus.textContent =
                    'Could not start microphone. Try again.';
            }

        } else {

            recognition.stop();

            voiceStatus.textContent = 'Processing your voice...';
        }

    });


    // Collect speech results
    recognition.onresult = function (event) {

        let currentTranscript = '';

        for (let i = event.resultIndex; i < event.results.length; i++) {

            const transcript = event.results[i][0].transcript;

            if (event.results[i].isFinal) {
                finalTranscript += ' ' + transcript;
            } else {
                currentTranscript += ' ' + transcript;
            }

        }

        voiceResult.textContent =
            'You said: ' + (finalTranscript + currentTranscript).trim();

    };


    // Process complete command after stopping
    recognition.onend = function () {

        isListening = false;

        startBtn.disabled = false;
        startBtn.textContent = '🎤 Start Voice Attendance';

        const spokenText = finalTranscript
            .toLowerCase()
            .replace(/\bcomma\b/g, ' ')
            .replace(/[,.]/g, ' ')
            .replace(/\s+/g, ' ')
            .trim();

        console.log('Complete Voice Command:', spokenText);

        if (!spokenText) {

            voiceStatus.textContent =
                'No voice detected. Please try again.';

            return;
        }

        voiceResult.textContent = 'You said: ' + spokenText;

        // Number word conversion
        const numberWords = {
            zero: '0',
            one: '1',
            two: '2',
            three: '3',
            four: '4',
            five: '5',
            six: '6',
            seven: '7',
            eight: '8',
            nine: '9',
            ten: '10'
        };

        // Find student ID
        const studentMatch = spokenText.match(
            /\bstudent(?:\s+id)?\s+(zero|one|two|three|four|five|six|seven|eight|nine|ten|\d+)\b/
        );

        // Find attendance status
        const attendanceMatch = spokenText.match(
            /\b(present|absent)\b/
        );

        if (!studentMatch || !attendanceMatch) {

            voiceStatus.textContent =
                'Could not understand. Say: Student five, Java, Present.';

            return;
        }

        const studentId =
            numberWords[studentMatch[1]] || studentMatch[1];

        // Extract subject
        const spokenSubject = spokenText
            .replace(studentMatch[0], '')
            .replace(attendanceMatch[0], '')
            .replace(/\b(subject|comma|please|is|mark|as)\b/g, '')
            .trim();

        if (!spokenSubject) {

            voiceStatus.textContent =
                'Please speak the subject name too.';

            return;
        }

        // Find matching subject
        const matchingOptions = Array.from(subjectSelect.options).filter(option => {

            const optionText = option.textContent.toLowerCase();

            return option.value &&
                (
                    optionText.includes(spokenSubject) ||
                    spokenSubject.includes(optionText.split("(")[0].trim())
                );

        });

        if (matchingOptions.length !== 1) {

            voiceStatus.textContent =
                'Subject not matched. Please select it manually.';

            return;
        }

        // Fill form
        studentInput.value = studentId;

        subjectSelect.value = matchingOptions[0].value;

        statusSelect.value =
            attendanceMatch[1] === 'present' ? 'Present' : 'Absent';

        methodInput.value = 'Voice';

        voiceStatus.textContent =
            'Details filled successfully! Verify before submitting.';

    };


    // Handle microphone errors
    recognition.onerror = function (event) {

        console.error('Voice Error:', event.error);

        if (event.error === 'not-allowed') {

            voiceStatus.textContent =
                'Microphone permission denied. Allow microphone access.';

        } else if (event.error === 'no-speech') {

            voiceStatus.textContent =
                'No speech detected. Please speak clearly.';

        } else {

            voiceStatus.textContent =
                'Voice recognition failed. Please try again.';
        }

    };


    // Manual changes reset method
    [studentInput, subjectSelect, statusSelect].forEach(field => {

        field.addEventListener('input', function () {
            methodInput.value = 'Manual';
        });

        field.addEventListener('change', function () {
            methodInput.value = 'Manual';
        });

    });

});


// ==========================================
// campustick - Personal / Group Photo Upload
// ==========================================

document.addEventListener('DOMContentLoaded', function () {

    const registrationPhoto =
        document.getElementById('registrationPhoto');

    const uploadStatus =
        document.getElementById('uploadStatus');

    // Run only on student registration page
    if (!registrationPhoto || !uploadStatus) {
        return;
    }

    registrationPhoto.addEventListener('change', function () {

        const file = registrationPhoto.files[0];

        if (!file) {
            return;
        }

        // Allowed image formats
        const allowedTypes = [
            'image/jpeg',
            'image/png',
            'image/webp'
        ];

        if (!allowedTypes.includes(file.type)) {

            uploadStatus.textContent =
                'Please select a JPG, PNG or WEBP image.';

            registrationPhoto.value = '';
            return;
        }

        // Maximum file size: 5 MB
        if (file.size > 5 * 1024 * 1024) {

            uploadStatus.textContent =
                'Image size must be less than 5 MB.';

            registrationPhoto.value = '';
            return;
        }

        const reader = new FileReader();

        reader.onload = function (event) {

            const faceImage = document.getElementById('faceImage');
            const facePreview = document.getElementById('facePreview');
            const faceVideo = document.getElementById('faceVideo');
            const captureFaceBtn = document.getElementById('captureFaceBtn');
            const cameraStatus = document.getElementById('cameraStatus');

            if (!faceImage || !facePreview || !faceVideo ||
                !captureFaceBtn || !cameraStatus) {

                uploadStatus.textContent =
                    'Registration photo elements were not found.';

                return;
            }

            // Store uploaded image as Base64
            faceImage.value = event.target.result;

            // Show uploaded image preview
            facePreview.src = event.target.result;
            facePreview.style.display = 'block';

            // Hide camera elements
            faceVideo.style.display = 'none';
            captureFaceBtn.style.display = 'none';

            cameraStatus.textContent = '';

            uploadStatus.textContent =
                'Photo uploaded successfully. Ready for face detection!';

        };

        reader.onerror = function () {

            uploadStatus.textContent =
                'Could not read the selected image.';

        };

        reader.readAsDataURL(file);

    });

});
