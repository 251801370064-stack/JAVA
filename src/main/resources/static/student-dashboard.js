const studentState = { view: 'dashboard', profile: null, stats: {}, returnTab: 'history' };
const studentContent = document.querySelector('#studentPageContent');
const titles = {
  dashboard: ['Dashboard', 'MEMBER OVERVIEW'], books: ['Browse books', 'THE COLLECTION'], search: ['Search books', 'FIND YOUR NEXT READ'],
  issues: ['My issued books', 'YOUR LOANS'], returns: ['My returned books', 'READING HISTORY'], fines: ['My fines', 'ACCOUNT DETAILS'],
  profile: ['My profile', 'PERSONAL DETAILS'], password: ['Change password', 'ACCOUNT SECURITY']
};

function studentTable(headers, rows, emptyText) {
  if (!rows.length) return `<div class="student-empty">${StudentPortal.escape(emptyText)}</div>`;
  return `<div class="student-table-wrap"><table class="student-table"><thead><tr>${headers.map(item => `<th>${StudentPortal.escape(item)}</th>`).join('')}</tr></thead><tbody>${rows.join('')}</tbody></table></div>`;
}
function studentPanel(title, subtitle, body, actions = '') {
  return `<section class="student-panel"><div class="student-panel-head"><div><h3>${StudentPortal.escape(title)}</h3><p>${StudentPortal.escape(subtitle)}</p></div>${actions ? `<div class="student-toolbar">${actions}</div>` : ''}</div>${body}</section>`;
}
function setView(view) {
  studentState.view = view;
  document.querySelector('#studentPageTitle').textContent = titles[view][0];
  document.querySelector('#studentKicker').textContent = titles[view][1];
  document.querySelectorAll('.student-nav-item').forEach(button => button.classList.toggle('active', button.dataset.view === view));
}
function money(value) { return new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(Number(value || 0)); }
function statusTag(value, warn = false) { return `<span class="student-pill ${warn ? 'warn' : ''}">${StudentPortal.escape(value)}</span>`; }

async function navigateStudent(view) {
  setView(view);
  studentContent.innerHTML = '<div class="loading-box">Loading your account…</div>';
  try {
    if (view === 'dashboard') await renderStudentDashboard();
    if (view === 'books' || view === 'search') await renderStudentBooks();
    if (view === 'issues') await renderStudentIssues();
    if (view === 'returns') await renderStudentReturns();
    if (view === 'fines') await renderStudentFines();
    if (view === 'profile') await renderStudentProfile();
    if (view === 'password') renderPasswordForm();
  } catch (error) {
    if (error.message.includes('401')) { window.location.replace('/student-login.html'); return; }
    studentContent.innerHTML = `<section class="student-panel"><div class="student-empty">${StudentPortal.escape(error.message)}</div></section>`;
  }
}

async function renderStudentDashboard() {
  const data = await StudentPortal.api('/api/student/dashboard');
  studentState.profile = data.profile; studentState.stats = data.stats;
  document.querySelector('#sidebarStudentName').textContent = data.profile.fullName;
  document.querySelector('#avatarInitials').textContent = data.profile.fullName.split(/\s+/).slice(0, 2).map(part => part[0]).join('').toUpperCase();
  document.querySelector('#studentToday').textContent = new Intl.DateTimeFormat(undefined, { weekday: 'short', month: 'short', day: 'numeric' }).format(new Date());
  const stats = [
    ['Currently issued', data.stats.current_issues || 0], ['Returned books', data.stats.returned_books || 0],
    ['Overdue books', data.stats.overdue_books || 0, true], ['Pending fines', money(data.stats.pending_fines)]
  ];
  const cards = stats.map(([label, value, warning]) => `<article class="student-stat"><div class="student-stat-label">${StudentPortal.escape(label)}</div><div class="student-stat-value ${warning && Number(value) > 0 ? 'warn' : ''}">${StudentPortal.escape(value)}</div></article>`).join('');
  const loans = data.recentIssuedBooks.map(item => `<tr><td>${StudentPortal.escape(item.book_title)}</td><td>${StudentPortal.escape(item.author)}</td><td>${StudentPortal.escape(item.due_on)}</td><td>${statusTag(item.overdue_status, item.overdue_status === 'OVERDUE')}</td></tr>`);
  studentContent.innerHTML = `<div class="student-intro"><div><h2>Welcome, ${StudentPortal.escape(data.profile.fullName.split(' ')[0])}</h2><p>Your reading activity and account at a glance.</p></div>${statusTag(data.profile.accountStatus)}</div><div class="student-stat-grid">${cards}</div>${studentPanel('Recently issued', 'Your current loans, ordered by due date', studentTable(['Book', 'Author', 'Due date', 'Status'], loans, 'You have no current loans.'))}<div class="student-panel"><div class="student-panel-head"><div><h3>Your profile</h3><p>${StudentPortal.escape(data.profile.studentId)} · ${StudentPortal.escape(data.profile.department)} · ${StudentPortal.escape(data.profile.yearOfStudy)}</p></div><button class="btn btn-outline-primary btn-sm" data-student-action="navigate" data-view="profile">View profile</button></div></div>`;
}

async function renderStudentBooks(query = '', category = '') {
  const [books, categories] = await Promise.all([
    StudentPortal.api(`/api/student/books/search?q=${encodeURIComponent(query)}&category=${encodeURIComponent(category)}`),
    StudentPortal.api('/api/student/book-categories')
  ]);
  const categoryOptions = ['<option value="">All categories</option>', ...categories.map(value => `<option ${category === value ? 'selected' : ''}>${StudentPortal.escape(value)}</option>`)].join('');
  const cards = books.map(book => `<article class="book-tile"><div class="book-cover">${book.coverImageUrl ? `<img src="${StudentPortal.escape(book.coverImageUrl)}" alt="Cover of ${StudentPortal.escape(book.title)}" loading="lazy" onerror="this.remove();this.parentElement.innerHTML='<i class=&quot;bi bi-book&quot; aria-hidden=&quot;true&quot;></i>'">` : '<i class="bi bi-book" aria-hidden="true"></i>'}</div><div class="book-info"><h3>${StudentPortal.escape(book.title)}</h3><p>by ${StudentPortal.escape(book.author)}</p><p>${StudentPortal.escape(book.publisher || 'Publisher not listed')}</p><div class="book-meta"><span>${StudentPortal.escape(book.category || 'General')}</span>${statusTag(`${book.availableQuantity} available`)}</div><div class="book-meta"><span>ISBN ${StudentPortal.escape(book.isbn)}</span></div></div></article>`).join('');
  const filters = `<input id="bookQuery" class="form-control" placeholder="Title, author, ISBN" value="${StudentPortal.escape(query)}"><select id="bookCategory" class="form-select">${categoryOptions}</select><button class="btn btn-outline-primary btn-sm" data-student-action="search-books">Search</button>`;
  studentContent.innerHTML = `<div class="student-intro"><div><h2>${studentState.view === 'search' ? 'Find a book' : 'Available collection'}</h2><p>Browse copies currently available in the library.</p></div></div>${studentPanel('Library collection', `${books.length} available title${books.length === 1 ? '' : 's'}`, books.length ? `<div class="book-grid">${cards}</div>` : '<div class="student-empty">No matching available books.</div>', filters)}`;
}

async function renderStudentIssues() {
  const issues = await StudentPortal.api('/api/student/my-issued-books');
  const rows = issues.map(item => `<tr><td>${StudentPortal.escape(item.book_title)}</td><td>${StudentPortal.escape(item.author)}</td><td>${StudentPortal.escape(item.issued_on)}</td><td>${StudentPortal.escape(item.due_on)}</td><td>${Number(item.remaining_days) < 0 ? `${Math.abs(Number(item.remaining_days))} days overdue` : `${item.remaining_days} days`}</td><td>${statusTag(item.overdue_status, item.overdue_status === 'OVERDUE')}</td></tr>`);
  studentContent.innerHTML = `<div class="student-intro"><div><h2>My issued books</h2><p>Loans associated with your student account only.</p></div></div>${studentPanel('Current loans', 'Due dates and status', studentTable(['Book', 'Author', 'Issue date', 'Due date', 'Time remaining', 'Status'], rows, 'No books are currently issued to you.'))}`;
}

async function renderStudentReturns() {
  const returned = await StudentPortal.api('/api/student/my-returned-books');
  const rows = returned.map(item => `<tr><td>${StudentPortal.escape(item.book_title)}</td><td>${StudentPortal.escape(item.author)}</td><td>${StudentPortal.escape(item.issued_on)}</td><td>${StudentPortal.escape(item.returned_on)}</td><td>${money(item.fine_amount)}</td><td>${statusTag(item.return_status)}</td></tr>`);
  studentContent.innerHTML = `<div class="student-intro"><div><h2>My returned books</h2><p>Your completed loans and recorded fines.</p></div></div>${studentPanel('Return history', 'Only your returned-book history is shown', studentTable(['Book', 'Author', 'Issue date', 'Return date', 'Fine', 'Status'], rows, 'No returned books in your history.'))}`;
}

async function renderStudentFines() {
  const [data, stats] = await Promise.all([StudentPortal.api('/api/student/my-fines'), StudentPortal.api('/api/student/dashboard')]);
  const records = data.records.map(item => `<tr><td>${StudentPortal.escape(item.book_title)}</td><td>${StudentPortal.escape(item.returned_on)}</td><td>${StudentPortal.escape(item.overdue_days)}</td><td>${money(item.amount)}</td><td>${money(item.paid_amount)}</td><td>${money(item.pending_amount)}</td><td>${statusTag(item.status, ['PENDING', 'PARTIAL'].includes(item.status))}</td></tr>`);
  const payments = data.payments.map(item => `<tr><td>${StudentPortal.escape(item.book_title)}</td><td>${StudentPortal.escape(item.paid_at)}</td><td>${money(item.amount)}</td></tr>`);
  const summary = `<div class="student-stat-grid"><article class="student-stat"><div class="student-stat-label">Pending balance</div><div class="student-stat-value warn">${money(stats.stats.pending_fines)}</div></article><article class="student-stat"><div class="student-stat-label">Paid fines</div><div class="student-stat-value">${money(stats.stats.paid_fines)}</div></article></div>`;
  studentContent.innerHTML = `<div class="student-intro"><div><h2>My fines</h2><p>Fine records are read-only. Contact the library desk for payment.</p></div></div>${summary}${studentPanel('Fine details', 'Overdue days and account balance', studentTable(['Book', 'Returned', 'Days overdue', 'Fine', 'Paid', 'Balance', 'Status'], records, 'No fines recorded.'))}${studentPanel('Payment history', 'Payments recorded by the library', studentTable(['Book', 'Paid at', 'Amount'], payments, 'No payments recorded.'))}`;
}

async function renderStudentProfile() {
  const profile = await StudentPortal.api('/api/student/profile'); studentState.profile = profile;
  studentContent.innerHTML = `<div class="student-intro"><div><h2>My profile</h2><p>Update your contact details. Student ID and role cannot be changed.</p></div></div><section class="student-panel"><div class="student-panel-head"><div><h3>Student information</h3><p>Account identity</p></div></div><form id="profileForm" class="student-form"><label>Student ID<input class="form-control" value="${StudentPortal.escape(profile.studentId)}" readonly></label><label>Email<input class="form-control" value="${StudentPortal.escape(profile.email)}" readonly></label><label>Department<input class="form-control" value="${StudentPortal.escape(profile.department)}" readonly></label><label>Year of study<input class="form-control" value="${StudentPortal.escape(profile.yearOfStudy)}" readonly></label><label>Full name<input class="form-control" name="fullName" maxlength="140" required value="${StudentPortal.escape(profile.fullName)}"></label><label>Phone<input class="form-control" name="phone" type="tel" pattern="\\+?[0-9][0-9\\s().-]{6,19}" required value="${StudentPortal.escape(profile.phone)}"></label><label class="full">Address<input class="form-control" name="address" maxlength="255" required value="${StudentPortal.escape(profile.address)}"></label><button class="btn btn-primary btn-sm" type="submit">Save profile</button></form></section>`;
  document.querySelector('#profileForm').addEventListener('submit', async event => {
    event.preventDefault(); const values = Object.fromEntries(new FormData(event.currentTarget));
    try { await StudentPortal.api('/api/student/profile', { method: 'PUT', body: JSON.stringify(values) }); StudentPortal.toast('Profile updated.'); await renderStudentProfile(); }
    catch (error) { StudentPortal.toast(StudentPortal.errorMessage(error), true); }
  });
}

function renderPasswordForm() {
  studentContent.innerHTML = `<div class="student-intro"><div><h2>Change password</h2><p>Confirm your current password before choosing a new one.</p></div></div><section class="student-panel"><div class="student-panel-head"><div><h3>Account security</h3><p>Passwords are stored as BCrypt hashes.</p></div></div><form id="passwordForm" class="student-form"><label class="full">Current password<input class="form-control" name="currentPassword" type="password" autocomplete="current-password" required></label><label>New password<input class="form-control" name="newPassword" type="password" minlength="10" maxlength="72" autocomplete="new-password" required></label><label>Confirm new password<input class="form-control" name="confirmPassword" type="password" minlength="10" maxlength="72" autocomplete="new-password" required></label><button class="btn btn-primary btn-sm" type="submit">Update password</button></form></section>`;
  document.querySelector('#passwordForm').addEventListener('submit', async event => {
    event.preventDefault(); const values = Object.fromEntries(new FormData(event.currentTarget));
    try { await StudentPortal.api('/api/student/change-password', { method: 'PUT', body: JSON.stringify(values) }); StudentPortal.toast('Password changed.'); event.currentTarget.reset(); }
    catch (error) { StudentPortal.toast(StudentPortal.errorMessage(error), true); }
  });
}

document.querySelector('#studentNav').addEventListener('click', event => {
  const button = event.target.closest('[data-view]'); if (button) navigateStudent(button.dataset.view);
});
studentContent.addEventListener('click', event => {
  const navigateButton = event.target.closest('[data-student-action="navigate"]');
  if (navigateButton) return navigateStudent(navigateButton.dataset.view);
  const searchButton = event.target.closest('[data-student-action="search-books"]');
  if (searchButton) renderStudentBooks(document.querySelector('#bookQuery').value, document.querySelector('#bookCategory').value);
});
document.querySelector('#studentLogout').addEventListener('click', async () => {
  try { await StudentPortal.api('/api/student/logout', { method: 'POST', body: '{}' }); } finally { window.location.replace('/student-login.html'); }
});

(async function initializeStudentPortal() {
  try { await StudentPortal.api('/api/student/profile'); await navigateStudent('dashboard'); }
  catch { window.location.replace('/student-login.html'); }
})();
