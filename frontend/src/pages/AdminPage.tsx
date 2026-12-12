import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { api } from '../api';
import type { EventDto, EventInput } from '../api';
import {
  ErrorBanner,
  Field,
  PageShell,
  SuccessBanner,
  formatDateTime,
  formatPrice,
  inputClass,
  primaryButtonClass,
  secondaryButtonClass,
} from '../components/ui';

interface EventForm {
  code: string;
  name: string;
  venue: string;
  category: string;
  startsAt: string; // datetime-local value: yyyy-MM-ddTHH:mm
  ticketPrice: string;
  seatsAvailable: string;
}

const EMPTY_FORM: EventForm = {
  code: '',
  name: '',
  venue: '',
  category: '',
  startsAt: '',
  ticketPrice: '',
  seatsAvailable: '',
};

/** ISO date-time -> value a datetime-local input understands (local time). */
function toLocalInputValue(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  const pad = (n: number) => String(n).padStart(2, '0');
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}`
  );
}

export default function AdminPage() {
  const [events, setEvents] = useState<EventDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [form, setForm] = useState<EventForm>(EMPTY_FORM);
  const [formErrors, setFormErrors] = useState<Partial<Record<keyof EventForm, string>>>({});
  const [editingId, setEditingId] = useState<number | null>(null);
  const [saving, setSaving] = useState(false);
  // Inline delete confirmation: id of the event awaiting confirmation.
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null);
  // Per-event "add seats" inputs, keyed by event id.
  const [seatInputs, setSeatInputs] = useState<Record<number, string>>({});

  const loadEvents = useCallback(async () => {
    setLoading(true);
    try {
      setEvents(await api.listEvents());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load events');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadEvents();
  }, [loadEvents]);

  function validate(): boolean {
    const errors: Partial<Record<keyof EventForm, string>> = {};
    if (!form.code.trim()) errors.code = 'Code is required';
    if (!form.name.trim()) errors.name = 'Name is required';
    if (!form.venue.trim()) errors.venue = 'Venue is required';
    if (!form.category.trim()) errors.category = 'Category is required';
    if (!form.startsAt) errors.startsAt = 'Start date/time is required';
    if (form.ticketPrice === '' || Number(form.ticketPrice) < 0)
      errors.ticketPrice = 'Enter a valid ticket price';
    if (form.seatsAvailable === '' || Number(form.seatsAvailable) < 0)
      errors.seatsAvailable = 'Enter a valid seat count';
    setFormErrors(errors);
    return Object.keys(errors).length === 0;
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!validate()) return;
    const input: EventInput = {
      code: form.code.trim(),
      name: form.name.trim(),
      venue: form.venue.trim(),
      category: form.category.trim(),
      // datetime-local has no seconds/zone; send a full local ISO date-time.
      startsAt: form.startsAt.length === 16 ? `${form.startsAt}:00` : form.startsAt,
      ticketPrice: Number(form.ticketPrice),
      seatsAvailable: Number(form.seatsAvailable),
    };
    setSaving(true);
    setError('');
    try {
      if (editingId !== null) {
        await api.updateEvent(editingId, input);
        setNotice(`Event "${input.name}" updated`);
      } else {
        await api.createEvent(input);
        setNotice(`Event "${input.name}" created`);
      }
      setForm(EMPTY_FORM);
      setEditingId(null);
      await loadEvents();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save event');
    } finally {
      setSaving(false);
    }
  }

  function startEdit(eventItem: EventDto) {
    setEditingId(eventItem.id);
    setForm({
      code: eventItem.code,
      name: eventItem.name,
      venue: eventItem.venue,
      category: eventItem.category,
      startsAt: toLocalInputValue(eventItem.startsAt),
      ticketPrice: String(eventItem.ticketPrice),
      seatsAvailable: String(eventItem.seatsAvailable),
    });
    setFormErrors({});
  }

  function cancelEdit() {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setFormErrors({});
  }

  async function handleDelete(eventItem: EventDto) {
    setError('');
    try {
      await api.deleteEvent(eventItem.id);
      setConfirmDeleteId(null);
      setNotice(`Event "${eventItem.name}" deleted`);
      await loadEvents();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete event');
    }
  }

  async function handleAddSeats(eventItem: EventDto) {
    const seats = Number(seatInputs[eventItem.id]);
    if (!Number.isInteger(seats) || seats <= 0) {
      setError('Enter a positive number of seats to add');
      return;
    }
    setError('');
    try {
      await api.addSeats(eventItem.id, seats);
      setSeatInputs((prev) => ({ ...prev, [eventItem.id]: '' }));
      setNotice(`Added ${seats} seats to "${eventItem.name}"`);
      await loadEvents();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not add seats');
    }
  }

  const setField = (key: keyof EventForm) => (e: { target: { value: string } }) =>
    setForm((prev) => ({ ...prev, [key]: e.target.value }));

  return (
    <PageShell title="Admin">
      {notice && (
        <div className="mb-4">
          <SuccessBanner message={notice} />
        </div>
      )}
      {error && (
        <div className="mb-4">
          <ErrorBanner message={error} />
        </div>
      )}

      <form
        onSubmit={handleSubmit}
        noValidate
        className="mb-8 grid grid-cols-1 gap-4 rounded-lg bg-white p-5 shadow sm:grid-cols-2"
      >
        <h2 className="text-lg font-semibold sm:col-span-2">
          {editingId !== null ? 'Edit Event' : 'Create Event'}
        </h2>
        <Field label="Code" value={form.code} onChange={setField('code')} error={formErrors.code} />
        <Field label="Name" value={form.name} onChange={setField('name')} error={formErrors.name} />
        <Field label="Venue" value={form.venue} onChange={setField('venue')} error={formErrors.venue} />
        <Field
          label="Category"
          value={form.category}
          onChange={setField('category')}
          error={formErrors.category}
        />
        <Field
          label="Starts At"
          type="datetime-local"
          value={form.startsAt}
          onChange={setField('startsAt')}
          error={formErrors.startsAt}
        />
        <Field
          label="Ticket Price"
          type="number"
          min={0}
          step="0.01"
          value={form.ticketPrice}
          onChange={setField('ticketPrice')}
          error={formErrors.ticketPrice}
        />
        <Field
          label="Seats Available"
          type="number"
          min={0}
          value={form.seatsAvailable}
          onChange={setField('seatsAvailable')}
          error={formErrors.seatsAvailable}
        />
        <div className="flex items-end gap-2">
          <button type="submit" disabled={saving} className={primaryButtonClass}>
            {editingId !== null ? 'Save Changes' : 'Create Event'}
          </button>
          {editingId !== null && (
            <button type="button" onClick={cancelEdit} className={secondaryButtonClass}>
              Cancel edit
            </button>
          )}
        </div>
      </form>

      {loading ? (
        <p className="text-slate-600">Loading events...</p>
      ) : events.length === 0 ? (
        <p className="text-slate-600">No events found</p>
      ) : (
        <ul className="space-y-4">
          {events.map((eventItem) => (
            <li key={eventItem.id} className="rounded-lg bg-white p-5 shadow">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <h3 className="font-semibold">
                    {eventItem.name}{' '}
                    <span className="text-sm font-normal text-slate-500">({eventItem.code})</span>
                  </h3>
                  <p className="text-sm text-slate-600">
                    {eventItem.venue} · {eventItem.category} · {formatDateTime(eventItem.startsAt)}
                  </p>
                  <p className="text-sm text-slate-600">
                    {formatPrice(eventItem.ticketPrice)} · {eventItem.seatsAvailable} seats available
                  </p>
                </div>
                <div className="flex gap-2">
                  <button type="button" onClick={() => startEdit(eventItem)} className={secondaryButtonClass}>
                    Edit
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteId(eventItem.id)}
                    className="rounded-md border border-red-300 bg-white px-4 py-2 text-sm font-medium text-red-700 hover:bg-red-50"
                  >
                    Delete
                  </button>
                </div>
              </div>

              {confirmDeleteId === eventItem.id && (
                <div className="mt-4 flex flex-wrap items-center gap-2 rounded-md bg-red-50 px-4 py-3">
                  <span className="text-sm text-red-700">
                    Delete &ldquo;{eventItem.name}&rdquo; permanently?
                  </span>
                  <button
                    type="button"
                    onClick={() => void handleDelete(eventItem)}
                    className="rounded-md bg-red-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-red-500"
                  >
                    Confirm delete
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteId(null)}
                    className={secondaryButtonClass}
                  >
                    Keep event
                  </button>
                </div>
              )}

              <div className="mt-4 flex items-end gap-2">
                <div>
                  <label
                    htmlFor={`add-seats-${eventItem.id}`}
                    className="mb-1 block text-sm font-medium text-slate-700"
                  >
                    Add seats
                  </label>
                  <input
                    id={`add-seats-${eventItem.id}`}
                    type="number"
                    min={1}
                    value={seatInputs[eventItem.id] ?? ''}
                    onChange={(e) =>
                      setSeatInputs((prev) => ({ ...prev, [eventItem.id]: e.target.value }))
                    }
                    className={`${inputClass} w-32`}
                  />
                </div>
                <button
                  type="button"
                  onClick={() => void handleAddSeats(eventItem)}
                  className={secondaryButtonClass}
                >
                  Add Seats
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </PageShell>
  );
}
