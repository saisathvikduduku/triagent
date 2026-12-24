import { useRef, useState } from "react";
import ReactMarkdown from "react-markdown";

type Message = { role: "user" | "assistant"; text: string };

const SUGGESTIONS = [
  "Payment service p99 latency is above 2 seconds. What do I do?",
  "Kafka consumer lag on order-events keeps growing",
  "Postgres disk is at 92% on orders-db-prod",
];

export default function App() {
  const [messages, setMessages] = useState<Message[]>([]);
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const [uploadNote, setUploadNote] = useState("");
  const sourceRef = useRef<EventSource | null>(null);

  function ask(question: string) {
    if (!question.trim() || busy) return;
    setMessages((m) => [...m, { role: "user", text: question }, { role: "assistant", text: "" }]);
    setInput("");
    setBusy(true);

    // Stream the answer token by token over Server-Sent Events.
    const es = new EventSource(`/api/chat/stream?question=${encodeURIComponent(question)}`);
    sourceRef.current = es;
    es.onmessage = (e) => {
      const token: string = JSON.parse(e.data).t;
      setMessages((m) => {
        const copy = [...m];
        copy[copy.length - 1] = { role: "assistant", text: copy[copy.length - 1].text + token };
        return copy;
      });
    };
    es.onerror = () => {
      es.close();
      setBusy(false);
    };
  }

  async function upload(file: File) {
    const form = new FormData();
    form.append("file", file);
    setUploadNote(`Uploading ${file.name}...`);
    const res = await fetch("/api/ingest", { method: "POST", body: form });
    const body = await res.json();
    setUploadNote(res.ok ? `Added ${body.file} (${body.chunks} chunks)` : `Upload failed: ${body.error}`);
  }

  return (
    <div className="app">
      <header>
        <h1>Triagent</h1>
        <span className="tag">AI incident copilot</span>
        <label className="upload">
          Add runbook
          <input type="file" accept=".md,.txt,.pdf,.docx" hidden
                 onChange={(e) => e.target.files?.[0] && upload(e.target.files[0])} />
        </label>
      </header>
      {uploadNote && <div className="note">{uploadNote}</div>}

      <main className="chat">
        {messages.length === 0 && (
          <div className="empty">
            <p>Describe the incident. Answers come from your runbooks.</p>
            {SUGGESTIONS.map((s) => (
              <button key={s} className="suggestion" onClick={() => ask(s)}>{s}</button>
            ))}
          </div>
        )}
        {messages.map((m, i) => (
          <div key={i} className={`msg ${m.role}`}>
            {m.role === "assistant" ? <ReactMarkdown>{m.text || "…"}</ReactMarkdown> : m.text}
          </div>
        ))}
      </main>

      <form className="composer" onSubmit={(e) => { e.preventDefault(); ask(input); }}>
        <input value={input} onChange={(e) => setInput(e.target.value)}
               placeholder="e.g. checkout is timing out" disabled={busy} />
        <button type="submit" disabled={busy || !input.trim()}>{busy ? "Thinking…" : "Ask"}</button>
      </form>
    </div>
  );
}
