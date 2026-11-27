const form = document.querySelector('#registerForm');
StudentPortal.setupForm(form);
form.querySelector('#confirmPassword').addEventListener('input', () => {
  const confirmation = form.querySelector('#confirmPassword');
  confirmation.setCustomValidity(confirmation.value === form.querySelector('#password').value ? '' : 'Passwords do not match.');
});
form.querySelector('#password').addEventListener('input', () => {
  const confirmation = form.querySelector('#confirmPassword');
  if (confirmation.value) confirmation.setCustomValidity(confirmation.value === form.querySelector('#password').value ? '' : 'Passwords do not match.');
});
form.addEventListener('submit', async event => {
  event.preventDefault();
  event.stopPropagation();
  if (!form.checkValidity()) { form.classList.add('was-validated'); return; }
  const data = Object.fromEntries(new FormData(form));
  const button = document.querySelector('#registerButton');
  button.disabled = true;
  button.querySelector('.spinner-border').classList.remove('d-none');
  try {
    await StudentPortal.api('/api/student/register', { method: 'POST', body: JSON.stringify(data) });
    window.location.assign('/student-login.html?registered=1');
  } catch (error) {
    StudentPortal.showMessage(StudentPortal.errorMessage(error));
    button.disabled = false;
    button.querySelector('.spinner-border').classList.add('d-none');
  }
});
