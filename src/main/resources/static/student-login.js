const form = document.querySelector('#loginForm');
StudentPortal.setupForm(form);
const params = new URLSearchParams(window.location.search);
if (params.get('registered')) StudentPortal.showMessage('Account created. Sign in with your student ID or email.', 'success');
if (params.get('reset')) StudentPortal.showMessage('Password updated. Sign in with your new password.', 'success');
form.addEventListener('submit', async event => {
  event.preventDefault(); event.stopPropagation();
  if (!form.checkValidity()) { form.classList.add('was-validated'); return; }
  const data = Object.fromEntries(new FormData(form));
  const button = document.querySelector('#loginButton'); button.disabled = true;
  button.querySelector('.spinner-border').classList.remove('d-none');
  try {
    const result = await StudentPortal.api('/api/student/login', { method: 'POST', body: JSON.stringify({ ...data, rememberMe: form.elements.rememberMe.checked }) });
    window.location.assign('/student-dashboard.html');
  } catch (error) {
    StudentPortal.showMessage(StudentPortal.errorMessage(error));
    button.disabled = false; button.querySelector('.spinner-border').classList.add('d-none');
  }
});
