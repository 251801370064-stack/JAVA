const form = document.querySelector('#forgotForm');
StudentPortal.setupForm(form);
form.addEventListener('submit', async event => {
  event.preventDefault(); event.stopPropagation();
  if (!form.checkValidity()) { form.classList.add('was-validated'); return; }
  const button = form.querySelector('button[type="submit"]'); button.disabled = true;
  try {
    const result = await StudentPortal.api('/api/student/forgot-password', { method: 'POST', body: JSON.stringify({ email: form.elements.email.value }) });
    StudentPortal.showMessage(result.message, 'success');
  } catch (error) { StudentPortal.showMessage(StudentPortal.errorMessage(error)); }
  finally { button.disabled = false; }
});
