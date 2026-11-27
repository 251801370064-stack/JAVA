const form = document.querySelector('#resetForm');
StudentPortal.setupForm(form);
const token = new URLSearchParams(window.location.search).get('token') || '';
form.querySelector('#confirmPassword').addEventListener('input', () => {
  const confirmation = form.querySelector('#confirmPassword');
  confirmation.setCustomValidity(confirmation.value === form.querySelector('#password').value ? '' : 'Passwords do not match.');
});
form.addEventListener('submit', async event => {
  event.preventDefault(); event.stopPropagation();
  if (!token) { StudentPortal.showMessage('This reset link is invalid or expired. Request a new one.'); return; }
  if (!form.checkValidity()) { form.classList.add('was-validated'); return; }
  try {
    await StudentPortal.api('/api/student/reset-password', { method: 'POST', body: JSON.stringify({ token, newPassword: form.elements.newPassword.value, confirmPassword: form.elements.confirmPassword.value }) });
    window.location.assign('/student-login.html?reset=1');
  } catch (error) { StudentPortal.showMessage(StudentPortal.errorMessage(error)); }
});
