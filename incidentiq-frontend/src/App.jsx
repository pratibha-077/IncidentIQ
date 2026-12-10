import { useEffect, useState } from 'react'
import './App.css'

const API = 'https://incidentiq-ai-backend-pratibha.onrender.com/api/incidents'

const emptyIncident = {
  title: '',
  description: '',
  severity: 'medium',
  status: 'open',
  affectedService: '',
}

function App() {
  const [incidents, setIncidents] = useState([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [searchInput, setSearchInput] = useState('')
  const [keyword, setKeyword] = useState('')
  const [status, setStatus] = useState('')
  const [severity, setSeverity] = useState('')
  const [modalOpen, setModalOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState(emptyIncident)
  const [saving, setSaving] = useState(false)
const [rcaIncident, setRcaIncident] = useState(null)
const [rcaLoading, setRcaLoading] = useState(false)
const [rcaResult, setRcaResult] = useState('')
const [rcaError, setRcaError] = useState('')
const [chatIncident, setChatIncident] = useState(null)
const [chatMessages, setChatMessages] = useState([])
const [chatInput, setChatInput] = useState('')
const [chatSending, setChatSending] = useState(false)
const [chatError, setChatError] = useState('')
const [updateIncident, setUpdateIncident] = useState(null)
const [updateMessage, setUpdateMessage] = useState('')
const [updateSaving, setUpdateSaving] = useState(false)
const [updateError, setUpdateError] = useState('')
const [latestTeamUpdate, setLatestTeamUpdate] = useState(null)
  async function loadIncidents() {
    setLoading(true)
    setError('')

    const params = new URLSearchParams({
      page: String(page),
      size: '5',
      sortBy: 'id',
      direction: 'desc',
    })

    let url = `${API}?${params}`

    if (keyword.trim()) {
      url = `${API}/search?${new URLSearchParams({
        ...Object.fromEntries(params),
        keyword: keyword.trim(),
      })}`
    } else if (status) {
      url = `${API}/status/${encodeURIComponent(status)}?${params}`
    } else if (severity) {
      url = `${API}/severity/${encodeURIComponent(severity)}?${params}`
    }

    try {
      const response = await fetch(url)
      if (!response.ok) throw new Error(`Request failed (${response.status})`)

      const data = await response.json()
      const pageIncidents = data.content ?? data
setIncidents(pageIncidents)

const updateLists = await Promise.all(
  pageIncidents.map(async (incident) => {
    try {
      const updateResponse = await fetch(`${API}/${incident.id}/updates`)
      return updateResponse.ok ? await updateResponse.json() : []
    } catch {
      return []
    }
  })
)

const latestUpdate = updateLists
  .flat()
  .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))[0] ?? null

setLatestTeamUpdate(latestUpdate)
      setTotalPages(data.totalPages ?? 1)
      setTotalElements(data.totalElements ?? data.length ?? 0)
    } catch {
      setError('Backend se connect nahi ho pa raha. Check karo ki Spring Boot chal raha hai.')
      setIncidents([])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadIncidents()
  }, [page, keyword, status, severity])

  function openCreate() {
    setEditingId(null)
    setForm(emptyIncident)
    setModalOpen(true)
  }

  function openEdit(incident) {
    setEditingId(incident.id)
    setForm({
      title: incident.title ?? '',
      description: incident.description ?? '',
      severity: incident.severity ?? 'medium',
      status: incident.status ?? 'open',
      affectedService: incident.affectedService ?? '',
    })
    setModalOpen(true)
  }

  async function saveIncident(event) {
    event.preventDefault()
    setSaving(true)

    try {
      const response = await fetch(
        editingId ? `${API}/${editingId}` : API,
        {
          method: editingId ? 'PUT' : 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(form),
        },
      )

      if (!response.ok) throw new Error('Save failed')

      setModalOpen(false)
      setForm(emptyIncident)
      await loadIncidents()
    } catch {
      setError('Incident save nahi hua. Backend aur required fields check karo.')
    } finally {
      setSaving(false)
    }
  }

  async function deleteIncident(id) {
    if (!window.confirm('Is incident ko delete karna hai?')) return

    try {
      const response = await fetch(`${API}/${id}`, { method: 'DELETE' })
      if (!response.ok) throw new Error('Delete failed')
      await loadIncidents()
    } catch {
      setError('Incident delete nahi hua.')
    }
  }
async function analyzeIncident(incident) {
  setRcaIncident(incident)
  setRcaLoading(true)
  setRcaResult('')
  setRcaError('')

  try {
    const response = await fetch(`${API}/${incident.id}/rca`, { method: 'POST' })
    const data = await response.json()

    if (!response.ok) throw new Error(data.message || `Request failed (${response.status})`)

    setRcaResult(data.analysis || 'No analysis returned.')
  } catch (error) {
    setRcaError(error.message || 'RCA analysis failed.')
  } finally {
    setRcaLoading(false)
  }
}
function openClientChat(incident) {
  setChatIncident(incident)
  setChatMessages([{
    role: 'assistant',
    content: `Hi! Ask me for an update about "${incident.title}".`,
  }])
  setChatInput('')
  setChatError('')
}

async function sendClientMessage(event) {
  event.preventDefault()

  const message = chatInput.trim()
  if (!message || !chatIncident || chatSending) return

  const nextMessages = [...chatMessages, { role: 'user', content: message }]
  setChatMessages(nextMessages)
  setChatInput('')
  setChatSending(true)
  setChatError('')

  const conversation = chatMessages.slice(-6)
    

  try {
    const response = await fetch(`${API}/${chatIncident.id}/client-chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ message, history: conversation }),
    })

    const data = await response.json()
    if (!response.ok) throw new Error(data.message || `Request failed (${response.status})`)

    setChatMessages((current) => [
      ...current,
      { role: 'assistant', content: data.reply },
    ])
  } catch (error) {
    setChatError(error.message || 'AI reply could not be received.')
  } finally {
    setChatSending(false)
  }
}
async function postIncidentUpdate(incident) {
  const message = window.prompt(
    `Enter a client-visible update for "${incident.title}"`
  )

  if (!message?.trim()) return

  try {
    const response = await fetch(`${API}/${incident.id}/updates`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ message: message.trim() }),
    })

    if (!response.ok) {
      throw new Error('Could not save the update.')
    }

    window.alert(
      'Update saved. IncidentIQ AI can now share it with the client.'
    )
  } catch (error) {
    window.alert(error.message || 'Could not post the update.')
  }
}
  function applySearch(event) {
    event.preventDefault()
    setPage(0)
    setStatus('')
    setSeverity('')
    setKeyword(searchInput)
  }

  function chooseStatus(value) {
    setPage(0)
    setKeyword('')
    setSearchInput('')
    setSeverity('')
    setStatus(value)
  }

  function chooseSeverity(value) {
    setPage(0)
    setKeyword('')
    setSearchInput('')
    setStatus('')
    setSeverity(value)
  }

  const openCount = incidents.filter((item) => item.status?.toLowerCase() === 'open').length
  const highCount = incidents.filter((item) => item.severity?.toLowerCase() === 'high').length
const latestUpdateIncident = incidents.find(
  (incident) =>
    String(incident.id) === String(latestTeamUpdate?.incidentId)
)
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand"><span className="brand-mark">I</span> IncidentIQ</div>
        <div className="side-label">WORKSPACE</div>
        <button className="nav-item active"><span>▦</span> Incident dashboard</button>
        <div className="sidebar-bottom">
          <div className="avatar">IQ</div>
          <div><strong>Incident team</strong><small>Operations</small></div>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div className="breadcrumb">Workspace <span>/</span> Incidents</div>
          <div className="live-status"><i /> Backend dashboard</div>
        </header>

        <section className="page-heading">
          <div>
            <p className="eyebrow">OPERATIONS CENTER</p>
            <h1>Incident dashboard</h1>
            <p className="subtitle">Track, search, and manage service incidents.</p>
          </div>
          <button className="primary-button" onClick={openCreate}>＋ New incident</button>
        </section>

        <section className="metrics">
          <article className="metric-card">
            <span className="metric-icon purple">▦</span>
            <div><small>Matching incidents</small><strong>{totalElements}</strong></div>
            <span className="metric-note">total</span>
          </article>
          <article className="metric-card">
            <span className="metric-icon orange">!</span>
            <div><small>Open on this page</small><strong>{openCount}</strong></div>
            <span className="metric-note">of 5</span>
          </article>
          <article className="metric-card">
            <span className="metric-icon red">↗</span>
            <div><small>High severity on this page</small><strong>{highCount}</strong></div>
            <span className="metric-note">of 5</span>
          </article>
        </section>
       <div className="overview-grid"></div>
        <section className="incident-panel">
          <div className="panel-heading">
            <div><h2>Incidents</h2><p>Browse and manage reported issues</p></div>
            <span className="count-badge">{totalElements} total</span>
          </div>

          <form className="toolbar" onSubmit={applySearch}>
            <div className="search-box">
              <span>⌕</span>
              <input
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
                placeholder="Search title or description"
              />
              {searchInput && <button type="button" onClick={() => { setSearchInput(''); setKeyword('') }}>×</button>}
            </div>
            <select value={status} onChange={(event) => chooseStatus(event.target.value)} aria-label="Filter by status">
              <option value="">All statuses</option>
              <option value="open">Open</option>
              <option value="in_progress">In progress</option>
              <option value="resolved">Resolved</option>
              <option value="closed">Closed</option>
            </select>
            <select value={severity} onChange={(event) => chooseSeverity(event.target.value)} aria-label="Filter by severity">
              <option value="">All severities</option>
              <option value="high">High</option>
              <option value="medium">Medium</option>
              <option value="low">Low</option>
            </select>
            <button className="search-button" type="submit">Search</button>
          </form>

          {error && <div className="error-banner">{error}</div>}

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>INCIDENT</th><th>SERVICE</th><th>SEVERITY</th><th>STATUS</th><th className="actions-heading">ACTIONS</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr><td colSpan="5" className="empty-state">Loading incidents…</td></tr>
                ) : incidents.length === 0 ? (
                  <tr><td colSpan="5" className="empty-state">{error ? 'Check backend connection and refresh.' : 'No incidents found.'}</td></tr>
                ) : incidents.map((incident) => (
                  <tr key={incident.id}>
                    <td>
                      <div className="incident-title"><span className="incident-id">#{incident.id}</span>{incident.title}</div>
                      <div className="description">{incident.description || 'No description provided'}</div>
                    </td>
                    <td>{incident.affectedService || <span className="muted">Unassigned</span>}</td>
                    <td><span className={`pill severity ${incident.severity?.toLowerCase()}`}>{incident.severity}</span></td>
                    <td><span className={`pill status ${incident.status?.toLowerCase()}`}>{(incident.status || '').replace('_', ' ')}</span></td>
                    <td className="row-actions">
                      <button onClick={() => openClientChat(incident)}>Client chat</button>
                      <button onClick={() => postIncidentUpdate(incident)}>
  Post update
</button>
                    <button onClick={() => analyzeIncident(incident)} disabled={rcaLoading}>
  {rcaLoading && rcaIncident?.id === incident.id ? 'Analyzing…' : 'Analyze RCA'}
</button>
                      <button onClick={() => openEdit(incident)}>Edit</button>
                      <button className="delete-action" onClick={() => deleteIncident(incident.id)}>Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            
          </div>

          <footer className="pagination">
            <span>Page {totalPages === 0 ? 0 : page + 1} of {totalPages}</span>
            <div>
              <button disabled={page === 0} onClick={() => setPage((current) => current - 1)}>Previous</button>
              <button disabled={totalPages === 0 || page + 1 >= totalPages} onClick={() => setPage((current) => current + 1)}>Next</button>
            </div>
          </footer>
        </section>
        <aside className="overview-side">
  <section className="overview-card">
    <div className="overview-card-heading">
      <div>
        <h2>Latest team update</h2>
        <p>Client-visible progress from the team</p>
      </div>
      <span className="update-dot" />
    </div>

    {latestTeamUpdate ? (
      <>
        <strong>
          {latestUpdateIncident?.title ??
            `Incident #${latestTeamUpdate.incidentId}`}
        </strong>
        <p>{latestTeamUpdate.message}</p>
      </>
    ) : (
      <p>No public team updates yet.</p>
    )}
  </section>

  <section className="assistant-preview">
    <p className="eyebrow">✦ INCIDENTIQ AI</p>
    <h2>Customer support assistant</h2>
    <p>
      Ask about an incident. AI uses its saved details and team updates.
    </p>

    <button
      className="primary-button"
      onClick={() =>
        latestUpdateIncident && openClientChat(latestUpdateIncident)
      }
      disabled={!latestUpdateIncident}
    >
      Open client chat
    </button>
  </section>


  <section className="assistant-preview">
    <p className="eyebrow">✦ INCIDENTIQ AI</p>
    <h2>Customer support assistant</h2>
    <p>Ask about an incident using its saved details and team updates.</p>
    <button
      type="button"
      className="primary-button"
      onClick={() =>
        latestUpdateIncident && openClientChat(latestUpdateIncident)
      }
      disabled={!latestUpdateIncident}
    >
      Open client chat
    </button>
  </section>
</aside>
      </main>

      {modalOpen && (
        <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && setModalOpen(false)}>
          <form className="incident-modal" onSubmit={saveIncident}>
            <div className="modal-heading">
              <div><p className="eyebrow">{editingId ? 'UPDATE RECORD' : 'NEW RECORD'}</p><h2>{editingId ? 'Edit incident' : 'Create incident'}</h2></div>
              <button type="button" className="close-button" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <label>Title<input required value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} placeholder="e.g. Payment service unavailable" /></label>
            <label>Description<textarea value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} rows="3" placeholder="Add details about the incident" /></label>
            <label>Affected service<input value={form.affectedService} onChange={(event) => setForm({ ...form, affectedService: event.target.value })} placeholder="e.g. Payments API" /></label>
            <div className="form-row">
              <label>Severity<select value={form.severity} onChange={(event) => setForm({ ...form, severity: event.target.value })}><option value="high">High</option><option value="medium">Medium</option><option value="low">Low</option></select></label>
              <label>Status<select value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value })}><option value="open">Open</option><option value="in_progress">In progress</option><option value="resolved">Resolved</option><option value="closed">Closed</option></select></label>
            </div>
            <div className="modal-actions">
              <button type="button" className="secondary-button" onClick={() => setModalOpen(false)}>Cancel</button>
              <button className="primary-button" disabled={saving}>{saving ? 'Saving…' : editingId ? 'Save changes' : 'Create incident'}</button>
            </div>
          </form>
        </div>
      )}
      {rcaIncident && (
  <div
    className="modal-backdrop"
    onMouseDown={(event) => {
      if (event.target === event.currentTarget) setRcaIncident(null)
    }}
  >
    <div className="incident-modal">
      <div className="modal-heading">
        <div>
          <p className="eyebrow">AI ROOT CAUSE ANALYSIS</p>
          <h2>{rcaIncident.title}</h2>
        </div>
        <button
          type="button"
          className="close-button"
          onClick={() => setRcaIncident(null)}
        >
          
        </button>
      </div>

      {rcaLoading ? (
        <p>Analyzing incident… this may take a little while.</p>
      ) : rcaError ? (
        <div className="error-banner">{rcaError}</div>
      ) : (
        <pre style={{ whiteSpace: 'pre-wrap', fontFamily: 'inherit' }}>
          {rcaResult}
        </pre>
      )}

      <div className="modal-actions">
        <button
          type="button"
          className="secondary-button"
          onClick={() => setRcaIncident(null)}
        >
          Close
        </button>
      </div>
    </div>
  </div>
)}
      {chatIncident && (
        <div className="chat-backdrop">
          <aside className="chat-panel">
            <div className="modal-heading">
              <div>
                <p className="eyebrow">INCIDENTIQ CLIENT CHAT</p>
                <h2>{chatIncident.title}</h2>
              </div>
              <button
                type="button"
                className="close-button"
                aria-label="Close chat"
                onClick={() => setChatIncident(null)}
              >
                ×
              </button>
            </div>

            <div className="chat-messages">
              {chatMessages.map((item, index) => (
                <div
                  key={index}
                  className={`chat-message ${item.role === 'user' ? 'user' : 'assistant'}`}
                >
                  {item.content}
                </div>
              ))}
              {chatSending && <p>IncidentIQ AI is replying…</p>}
            </div>

            {chatError && <div className="error-banner">{chatError}</div>}

            <form className="chat-form" onSubmit={sendClientMessage}>
              <input
                value={chatInput}
                onChange={(event) => setChatInput(event.target.value)}
                placeholder="Ask about this incident…"
                aria-label="Message IncidentIQ AI"
                disabled={chatSending}
              />
              <button
                className="primary-button"
                disabled={chatSending || !chatInput.trim()}
              >
                Send
              </button>
            </form>
          </aside>
        </div>
      )}
    </div>
  )
}

export default App