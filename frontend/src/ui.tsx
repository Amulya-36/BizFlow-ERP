import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react';
import { X } from 'lucide-react';
import { api, message } from './api';

export function useRecords<T>(path: string) {
  const [data, setData] = useState<T>();
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setError('');
    api.get<T>(path, {signal: controller.signal}).then(response => setData(response.data))
      .catch(error => { if (!controller.signal.aborted) setError(message(error)); });
    return () => controller.abort();
  }, [path, revision]);
  return {data, error, refresh: () => setRevision(value => value + 1)};
}

export function Notice({text}: {text: string}) {
  return text ? <div className="notice" role="alert">{text}</div> : null;
}
export function Heading({title, description, actions}: {title: string; description: string; actions?: ReactNode}) {
  return <header className="page-heading"><div><h1>{title}</h1><p>{description}</p></div><div className="heading-actions">{actions}</div></header>;
}
export function Table({headings, rows, loading}: {headings: string[]; rows: ReactNode[][]; loading?: boolean}) {
  return <div className="panel table-wrap"><table><thead><tr>{headings.map(h => <th scope="col" key={h}>{h}</th>)}</tr></thead>
    <tbody>{rows.length ? rows.map((row, index) => <tr key={index}>{row.map((cell, col) => <td key={col}>{cell}</td>)}</tr>)
      : <tr><td className="empty" colSpan={headings.length}>{loading ? 'Loading records…' : 'No records to display.'}</td></tr>}</tbody>
  </table></div>;
}
export function Modal({title, close, children, busy}: {title: string; close: () => void; children: ReactNode; busy?: boolean}) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => { dialog.current?.showModal(); }, []);
  return <dialog ref={dialog} aria-labelledby="dialog-title" onCancel={event => {event.preventDefault(); if (!busy) close();}}>
    <div className="dialog-header"><h2 id="dialog-title">{title}</h2><button className="icon" type="button" aria-label="Close" onClick={close} disabled={busy}><X size={19}/></button></div>
    {children}
  </dialog>;
}
export type Field = {name: string; label: string; type?: string; required?: boolean; options?: string[]; min?: number; max?: number; step?: string; initial?: string | number; maxLength?: number};
export function FieldLabel({label, required = true}: {label: string; required?: boolean}) {
  return <span>{label}{required ? <span className="required-mark" aria-hidden="true"> *</span> : ' (Optional)'}</span>;
}
export function Fields({fields}: {fields: Field[]}) {
  return <div className="fields">{fields.map(field => <label key={field.name}><FieldLabel label={field.label} required={field.required}/>
    {field.options ? <select name={field.name} defaultValue={field.initial} required={field.required ?? true}>{field.options.map(option => <option key={option}>{option}</option>)}</select>
      : <input name={field.name} type={field.type || 'text'} required={field.required ?? true} min={field.min} max={field.max}
        step={field.step} defaultValue={field.initial} maxLength={field.maxLength} minLength={field.type === 'password' ? 8 : undefined} />}
  </label>)}</div>;
}
export function formValues(event: FormEvent<HTMLFormElement>, fields: Field[]) {
  const form = new FormData(event.currentTarget);
  return Object.fromEntries(fields.map(field => {
    const value = String(form.get(field.name) ?? '').trim();
    return [field.name, field.type === 'number' ? Number(value) : field.type === 'password' ? form.get(field.name) : value];
  }));
}
export function Editor({title, fields, close, save}: {title: string; fields: Field[]; close: () => void; save: (body: Record<string, unknown>) => Promise<unknown>}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = formValues(event, fields);
    setBusy(true);
    setError('');
    try { await save(body); close(); }
    catch (error) { setError(message(error)); }
    finally { setBusy(false); }
  }
  return <Modal title={title} close={close} busy={busy}><form onSubmit={submit}><Notice text={error}/><Fields fields={fields}/>
    <div className="dialog-actions"><button type="button" className="secondary" onClick={close} disabled={busy}>Cancel</button>
      <button className="primary" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button></div></form></Modal>;
}
