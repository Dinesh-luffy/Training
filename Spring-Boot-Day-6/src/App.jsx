import React, { useEffect, useMemo, useState } from "react";
import { Check, CheckCheck, Circle, ClipboardList, ListTodo, Plus, Search, Trash2, Pencil, X, CalendarDays, Sparkles } from "lucide-react";

const KEY = "day6-taskflow-tasks";
const PRIORITIES = ["low", "medium", "high"];

function loadTasks() {
  try {
    const value = JSON.parse(localStorage.getItem(KEY) || "[]");
    return Array.isArray(value) ? value : [];
  } catch {
    return [];
  }
}

export default function App() {
  const [tasks, setTasks] = useState(loadTasks);
  const [newTask, setNewTask] = useState("");
  const [priority, setPriority] = useState("medium");
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("all");
  const [editing, setEditing] = useState(null);
  const [editText, setEditText] = useState("");

  useEffect(() => localStorage.setItem(KEY, JSON.stringify(tasks)), [tasks]);

  const total = tasks.length;
  const completed = tasks.filter(t => t.completed).length;
  const pending = total - completed;
  const progress = total ? Math.round(completed / total * 100) : 0;
  const shown = useMemo(() => tasks.filter(t =>
    t.text.toLowerCase().includes(search.trim().toLowerCase()) &&
    (filter === "all" || (filter === "active" && !t.completed) || (filter === "completed" && t.completed))
  ), [tasks, search, filter]);

  function addTask(e) {
    e.preventDefault();
    const text = newTask.trim();
    if (!text) return;
    setTasks(old => [{ id: crypto.randomUUID(), text, priority, completed: false }, ...old]);
    setNewTask("");
    setPriority("medium");
  }

  function toggle(id) {
    setTasks(old => old.map(t => t.id === id ? { ...t, completed: !t.completed } : t));
  }

  function remove(id) {
    setTasks(old => old.filter(t => t.id !== id));
    if (editing === id) setEditing(null);
  }

  function beginEdit(task) {
    setEditing(task.id);
    setEditText(task.text);
  }

  function saveEdit(id) {
    const text = editText.trim();
    if (!text) return;
    setTasks(old => old.map(t => t.id === id ? { ...t, text } : t));
    setEditing(null);
    setEditText("");
  }

  function clearAll() {
    if (total && window.confirm("Delete all tasks? This cannot be undone.")) setTasks([]);
  }

  const date = new Intl.DateTimeFormat("en", { weekday: "long", month: "long", day: "numeric" }).format(new Date());

  return (
    <main className="page">
      <div className="orb orb-a" /><div className="orb orb-b" />
      <section className="card">
        <header className="topbar">
          <div className="brand"><span className="brand-icon"><ListTodo size={22} /></span>Task<span>Flow</span></div>
          <div className="date"><CalendarDays size={15} />{date}</div>
        </header>

        <section className="hero">
          <div>
            <div className="eyebrow"><Sparkles size={14} /> YOUR PERSONAL TASK SPACE</div>
            <h1>Make today <em>count.</em></h1>
            <p>Small steps every day lead to big results. What would you like to get done?</p>
          </div>
          <div className="progress" style={{ "--progress": `${progress}%` }}><div><b>{progress}%</b><small>complete</small></div></div>
        </section>

        <section className="stats">
          <article><div className="stat-icon purple"><ClipboardList size={19} /></div><div><small>Total tasks</small><strong>{total}</strong></div></article>
          <article><div className="stat-icon green"><CheckCheck size={19} /></div><div><small>Completed</small><strong>{completed}</strong></div></article>
          <article><div className="stat-icon orange"><Circle size={19} /></div><div><small>Pending</small><strong>{pending}</strong></div></article>
        </section>

        <section className="composer">
          <h2>Add a task</h2>
          <p>Write it down, set a priority, and get it out of your head.</p>
          <form onSubmit={addTask}>
            <input
              value={newTask}
              onChange={e => setNewTask(e.target.value)}
              placeholder="e.g. Finish my React assignment..."
              maxLength={120}
              aria-label="New task"
            />
            <select
              className="priority-select"
              value={priority}
              onChange={e => setPriority(e.target.value)}
              aria-label="Task priority"
            >
              {PRIORITIES.map(p => (
                <option key={p} value={p}>{p.charAt(0).toUpperCase() + p.slice(1)} priority</option>
              ))}
            </select>
            <button className="add" type="submit" disabled={!newTask.trim()}><Plus size={18} /> Add task</button>
          </form>
        </section>

        <section className="list-section">
          <div className="list-head">
            <h2>My tasks <span className="count">{total}</span></h2>
            <label className="search">
              <Search size={16} />
              <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Search tasks..." />
              {search && <button type="button" onClick={() => setSearch("")} aria-label="Clear search"><X size={14} /></button>}
            </label>
          </div>

          <div className="filters">
            {[["all", `All (${total})`], ["active", `Pending (${pending})`], ["completed", `Completed (${completed})`]].map(([key, label]) => (
              <button key={key} className={filter === key ? "active" : ""} onClick={() => setFilter(key)}>{label}</button>
            ))}
            <span className="spacer" />
            {completed > 0 && <button className="minor" onClick={() => setTasks(old => old.filter(t => !t.completed))}>Clear completed</button>}
            {total > 0 && <button className="minor danger" onClick={clearAll}><Trash2 size={13} /> Clear all</button>}
          </div>

          <div className="tasks">
            {shown.length === 0 ? (
              <div className="empty">
                <div><ListTodo size={27} /></div>
                <b>{search ? "No matching tasks" : filter === "completed" ? "Nothing completed yet" : filter === "active" ? "You're all caught up!" : "Your list is clear"}</b>
                <p>{search ? "Try another search word." : "Add a task above to get started."}</p>
              </div>
            ) : (
              shown.map(task => {
                const taskPriority = task.priority || "medium";
                return (
                  <article className={`task ${task.completed ? "done" : ""}`} key={task.id}>
                    <button
                      className={`check ${task.completed ? "checked" : ""}`}
                      onClick={() => toggle(task.id)}
                      aria-label={task.completed ? "Mark pending" : "Mark completed"}
                    >
                      {task.completed && <Check size={15} />}
                    </button>
                    {editing === task.id ? (
                      <form className="edit" onSubmit={e => { e.preventDefault(); saveEdit(task.id); }}>
                        <input
                          autoFocus
                          value={editText}
                          onChange={e => setEditText(e.target.value)}
                          onKeyDown={e => { if (e.key === "Escape") setEditing(null); }}
                          maxLength={120}
                        />
                        <button aria-label="Save edit" className="save"><Check size={17} /></button>
                        <button type="button" aria-label="Cancel edit" onClick={() => setEditing(null)}><X size={17} /></button>
                      </form>
                    ) : (
                      <>
                        <div className="task-text">
                          <span>{task.text}</span>
                          <div className="task-meta">
                            <small>{task.completed ? "Completed" : "To do"}</small>
                            <span className={`priority-tag ${taskPriority}`}>{taskPriority}</span>
                          </div>
                        </div>
                        <div className="actions">
                          <button onClick={() => beginEdit(task)} aria-label="Edit task"><Pencil size={16} /></button>
                          <button className="delete" onClick={() => remove(task.id)} aria-label="Delete task"><Trash2 size={16} /></button>
                        </div>
                      </>
                    )}
                  </article>
                );
              })
            )}
          </div>
        </section>

        <footer>
          <span><i /> Saved automatically on this device</span>
          <span>{pending} task{pending === 1 ? "" : "s"} left to do</span>
        </footer>
      </section>
      <p className="tagline">A little progress each day adds up to big results.</p>
    </main>
  );
}
