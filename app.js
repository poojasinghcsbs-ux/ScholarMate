const appStyle = document.createElement('style');
appStyle.textContent = '#appMessage{position:fixed;right:24px;bottom:24px;z-index:9999;background:#4c1220;color:#fff;padding:14px 18px;border-radius:8px;box-shadow:0 8px 22px #0003;font:13px Inter,Arial,sans-serif;transform:translateY(110px);transition:transform .25s}#appMessage.show{transform:translateY(0)}';
document.head.append(appStyle);

const API_BASE_URL = 'http://localhost:8080/api/auth';
const KEY_PROFILE = 'scholarMateProfile';
const KEY_SESSION = 'scholarMateSession';
const KEY_TOKEN = 'scholarMateToken';
const KEY_ACTIVE_TAB = 'scholarMateActiveTab';

const clearAuthStorage = () => {
    localStorage.removeItem(KEY_SESSION);
    localStorage.removeItem(KEY_TOKEN);
    localStorage.removeItem(KEY_PROFILE);
    localStorage.removeItem(KEY_ACTIVE_TAB);
};
window.clearAuthStorage = clearAuthStorage;

const showMessage = (message) => {
    let box = document.getElementById('appMessage');
    if (!box) {
        box = document.createElement('div');
        box.id = 'appMessage';
        document.body.append(box);
    }
    box.textContent = message;
    box.classList.add('show');
    setTimeout(() => box.classList.remove('show'), 3500);
};

// Global helpers for JWT and current user profile
window.getAuthToken = () => localStorage.getItem(KEY_TOKEN);
window.fetchCurrentUser = async () => {
    const token = window.getAuthToken();
    if (!token) return null;
    const response = await fetch(`${API_BASE_URL}/me`, {
        headers: { 'Authorization': `Bearer ${token}` }
    });
    if (!response.ok) {
        if (response.status === 401 || response.status === 403) {
            clearAuthStorage();
        }
        throw new Error('Session expired or invalid.');
    }
    return await response.json();
};

const signupForm = document.getElementById('signupForm');
if (signupForm) {
    signupForm.addEventListener('submit', async (event) => {
        event.preventDefault();

        const nameInput = document.getElementById('signupName');
        const emailInput = document.getElementById('signupEmail');
        const phoneInput = document.getElementById('signupPhone');
        const roleInput = document.getElementById('signupRole');
        const passwordInput = document.getElementById('signupPassword');
        const confirmInput = document.getElementById('signupConfirmPassword');
        const termsInput = document.getElementById('termsAccepted');

        const name = nameInput ? nameInput.value.trim() : '';
        const email = emailInput ? emailInput.value.trim().toLowerCase() : '';
        const phone = phoneInput ? phoneInput.value.trim() : '';
        const role = roleInput ? roleInput.value : 'Student';
        const password = passwordInput ? passwordInput.value : '';
        const confirm = confirmInput ? confirmInput.value : '';
        const accepted = termsInput ? termsInput.checked : true;

        if (!name || !email || !password) {
            showMessage('Please fill in your name, email, and password.');
            return;
        }
        if (password.length < 6) {
            showMessage('Password must be at least 6 characters long.');
            return;
        }
        if (password !== confirm) {
            showMessage('Passwords do not match.');
            return;
        }
        if (!accepted) {
            showMessage('Please accept the Terms of Service and Privacy Policy.');
            return;
        }

        const submitBtn = signupForm.querySelector('button[type="submit"]');
        const originalBtnHtml = submitBtn ? submitBtn.innerHTML : '';
        if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.textContent = 'Creating account...';
        }

        try {
            const response = await fetch(`${API_BASE_URL}/signup`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    fullName: name,
                    email: email,
                    password: password
                })
            });

            const data = await response.json().catch(() => ({}));

            if (!response.ok) {
                let errorMsg = data.message;
                if (data.validationErrors) {
                    const firstKey = Object.keys(data.validationErrors)[0];
                    errorMsg = data.validationErrors[firstKey];
                }
                if (response.status === 409) {
                    errorMsg = data.message || 'An account with this email already exists.';
                }
                throw new Error(errorMsg || 'Failed to create account.');
            }

            // Step 2: Auto-login immediately after signup to obtain JWT
            const loginResponse = await fetch(`${API_BASE_URL}/login`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    email: email,
                    password: password
                })
            });

            const loginData = await loginResponse.json().catch(() => ({}));

            if (!loginResponse.ok) {
                throw new Error(loginData.message || 'Account created successfully, but auto-login failed. Please log in.');
            }

            // Store JWT token safely
            localStorage.setItem(KEY_TOKEN, loginData.token);

            // Save user profile without password
            const user = loginData.user || data;
            const profile = JSON.parse(localStorage.getItem(KEY_PROFILE) || '{}');
            localStorage.setItem(KEY_PROFILE, JSON.stringify({
                ...profile,
                fullName: user.fullName || name,
                email: user.email || email,
                phone: phone
            }));

            localStorage.setItem(KEY_SESSION, JSON.stringify({
                id: user.id,
                name: user.fullName || name,
                email: user.email || email,
                role: role
            }));

            showMessage('Account created successfully! Redirecting...');
            setTimeout(() => {
                window.location.href = 'profile.html';
            }, 800);
        } catch (err) {
            if (err.message.includes('Failed to fetch') || err.message.includes('NetworkError')) {
                showMessage('Unable to connect to the authentication server. Please ensure the backend is running at http://localhost:8080.');
            } else {
                showMessage(err.message);
            }
        } finally {
            if (submitBtn) {
                submitBtn.disabled = false;
                submitBtn.innerHTML = originalBtnHtml;
            }
        }
    });
}

const loginForm = document.getElementById('loginForm');
if (loginForm) {
    loginForm.addEventListener('submit', async (event) => {
        event.preventDefault();

        const emailInput = document.getElementById('loginEmail');
        const passwordInput = document.getElementById('password');

        const email = emailInput ? emailInput.value.trim().toLowerCase() : '';
        const password = passwordInput ? passwordInput.value : '';

        if (!email || !password) {
            showMessage('Please enter both your email and password.');
            return;
        }

        const submitBtn = loginForm.querySelector('button[type="submit"]');
        const originalBtnHtml = submitBtn ? submitBtn.innerHTML : '';
        if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.textContent = 'Logging in...';
        }

        try {
            const response = await fetch(`${API_BASE_URL}/login`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    email: email,
                    password: password
                })
            });

            const data = await response.json().catch(() => ({}));

            if (!response.ok) {
                const errorMsg = data.message || (response.status === 401 ? 'Invalid email or password.' : 'Login failed.');
                throw new Error(errorMsg);
            }

            // Store JWT token safely
            localStorage.setItem(KEY_TOKEN, data.token);

            const user = data.user || {};
            const profile = JSON.parse(localStorage.getItem(KEY_PROFILE) || '{}');
            localStorage.setItem(KEY_PROFILE, JSON.stringify({
                ...profile,
                fullName: user.fullName || profile.fullName || 'Student User',
                email: user.email || email
            }));

            localStorage.setItem(KEY_SESSION, JSON.stringify({
                id: user.id,
                name: user.fullName || 'Student User',
                email: user.email || email,
                role: 'Student'
            }));

            showMessage('Login successful! Redirecting...');
            setTimeout(() => {
                window.location.href = 'profile.html';
            }, 800);
        } catch (err) {
            if (err.message.includes('Failed to fetch') || err.message.includes('NetworkError')) {
                showMessage('Unable to connect to the authentication server. Please ensure the backend is running at http://localhost:8080.');
            } else {
                showMessage(err.message);
            }
        } finally {
            if (submitBtn) {
                submitBtn.disabled = false;
                submitBtn.innerHTML = originalBtnHtml;
            }
        }
    });
}

document.querySelectorAll('[data-social-provider]').forEach(button => {
    button.addEventListener('click', () => showMessage(`${button.dataset.socialProvider} sign-in needs a secure backend connection.`));
});

document.querySelectorAll('[data-logout]').forEach(link => {
    link.addEventListener('click', () => {
        clearAuthStorage();
    });
});

document.querySelectorAll('[data-forgot-password]').forEach(link => {
    link.addEventListener('click', (event) => {
        event.preventDefault();
        showMessage('Please contact support or register a new account to reset your credentials.');
    });
});
