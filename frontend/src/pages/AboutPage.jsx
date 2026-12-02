import './AboutPage.css';
import GitHubIcon from '@mui/icons-material/GitHub';
import EmailIcon from '@mui/icons-material/Email';
import LinkedInIcon from '@mui/icons-material/LinkedIn';

const appInfo = {
  name: 'SlotWise-Camp',
  tagline: 'Smart Slots. Seamless Campus.',
  description:
    'SlotWise-Camp is a campus resource booking web app where students and staff book labs, halls, sports turf, equipment and reference books, share rooms by seat, join waitlists and keep track of their usage, while admins manage resources and view reports.',
  purpose:
    'Built so a campus never double-books a room: the database itself guarantees that capacity is never exceeded, which keeps booking fair, fast and conflict-free.',
};

const nameMeaning = [
  { part: 'Slot', text: 'A time slot is the unit of everything: pick a free window, book it, done.' },
  { part: 'Wise', text: 'Smart rules are built in: seat limits, daily and monthly limits, a booking window and a fair waitlist.' },
  { part: 'Camp', text: 'Short for campus: labs, halls, turf and equipment, shared by everyone on it.' },
];

const author = {
  name: 'Mupplisanjay P',
  role: 'Full-stack developer',
  bio: 'Designed and built SlotWise-Camp end to end: the PostgreSQL schema with the capacity trigger, the Spring Boot REST API with JWT security and role-based rules, and the React interface covering booking, recurring bookings, waitlist promotion, reports and automated tests.',
};

const techStack = [
  'React with Vite for a fast single-page frontend',
  'Plain CSS built from a written design spec (DESIGN.md)',
  'Java 17 and Spring Boot 3 REST API',
  'PostgreSQL with time ranges, a capacity trigger, CTEs and window functions',
  'JdbcTemplate for plain SQL, with @Transactional and savepoints',
  'Spring Security with JWT authentication and BCrypt password hashing',
  'JUnit 5 and MockMvc tests, including a 10-thread concurrency test',
];

const features = [
  'Secure login with three roles: Student, Staff and Admin',
  'Seat-based booking: students book seats, staff can book the whole room',
  'Equipment and reference books booked as single items',
  'Free-slot search that shows how many seats are free',
  'Overbooking blocked by PostgreSQL, with clear conflict messages',
  'Recurring weekly bookings that save all dates or none',
  'Waitlist with automatic promotion when a booking is cancelled',
  'Daily and monthly booking limits, and a booking window',
  'Cancellation with confirmation, closing one hour before the start',
  'My bookings and All bookings views',
  'Admin reports: utilization, peak hours, top users and cancellation rate',
];

const contact = {
  name: 'Mupplisanjay P',
  github: 'https://github.com/muppli-sanjay',
  email: 'mupplisanjay03@gmail.com',
  linkedin: 'https://www.linkedin.com/in/mupplisanjay-p03',
};


export default function AboutPage() {
  return (
    <div className="about">
      <section className="about-hero">
        <img src="/icon.png" alt="" className="about-logo" />
        <h2>About {appInfo.name}</h2>
        <p className="about-tagline">{appInfo.tagline}</p>
        <p className="about-lead">{appInfo.description}</p>
        <p className="about-purpose">{appInfo.purpose}</p>
      </section>

      <section>
        <h3>What the name means</h3>
        <div className="about-grid">
          {nameMeaning.map((n) => (
            <div className="about-card" key={n.part}>
              <h4 className="about-accent">{n.part}</h4>
              <p>{n.text}</p>
            </div>
          ))}
        </div>
      </section>

      <section>
        <h3>Who built it</h3>
        <div className="about-grid one">
          <div className="about-card">
            <h4>{author.name}</h4>
            <span className="about-role">{author.role}</span>
            <p>{author.bio}</p>
          </div>
        </div>
      </section>

      <section>
        <h3>What it is built with</h3>
        <ul className="about-list check">
          {techStack.map((t) => <li key={t}>{t}</li>)}
        </ul>
      </section>

      <section>
        <h3>Features</h3>
        <ul className="about-list star">
          {features.map((f) => <li key={f}>{f}</li>)}
        </ul>
      </section>

      <section>
        <h3>Contact</h3>
        <div className="about-grid one">
          <div className="about-card">
            <h4>{contact.name}</h4>
            <ul className="about-links">
              <li>
                <span>
                  <GitHubIcon fontSize="small" /> GitHub
                </span>
                <a href={contact.github} target="_blank" rel="noopener noreferrer">Open profile</a>
              </li>
              <li>
                <span>
                  <EmailIcon fontSize="small" /> Email
                </span>
                <a href={`mailto:${contact.email}`}>{contact.email}</a>
              </li>
              <li>
                <span>
                  <LinkedInIcon fontSize="small" /> LinkedIn
                </span>
                <a href={contact.linkedin} target="_blank" rel="noopener noreferrer">Open profile</a>
              </li>
            </ul>
          </div>
        </div>
      </section>
    </div>
  );
}