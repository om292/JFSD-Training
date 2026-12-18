import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { requests } from '../api/endpoints.js';

const EMPTY = { title: '', description: '', category: 'IT', priority: 'MEDIUM' };

/** Create a DRAFT. Field errors come from the backend's @Valid checks (400 + errors map). */
export default function RequestFormPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');

  function handleChange(event) {
    const { name, value } = event.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrors({});
    setMessage('');
    try {
      const res = await requests.create(form);
      navigate(`/requests/${res.data.id}`);       // open the new DRAFT
    } catch (err) {
      setErrors(err.errors ?? {});                 // { title: "must not be blank", ... }
      setMessage(err.message);
    }
  }

  return (
    <section>
      <h1>New request</h1>
      <form className="card form" onSubmit={handleSubmit} noValidate>
        <label>Title
          <input name="title" value={form.title} onChange={handleChange} maxLength={120} />
          {errors.title && <span className="error">{errors.title}</span>}
        </label>
        <label>Description
          <textarea name="description" value={form.description} onChange={handleChange} rows={4} />
          {errors.description && <span className="error">{errors.description}</span>}
        </label>
        <label>Category
          <select name="category" value={form.category} onChange={handleChange}>
            {['IT', 'HR', 'FINANCE', 'PROCUREMENT', 'GENERAL'].map((c) => <option key={c}>{c}</option>)}
          </select>
        </label>
        <label>Priority
          <select name="priority" value={form.priority} onChange={handleChange}>
            {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((p) => <option key={p}>{p}</option>)}
          </select>
        </label>
        {message && <p className="error" role="alert">{message}</p>}
        <button type="submit">Save as draft</button>
      </form>
    </section>
  );
}
