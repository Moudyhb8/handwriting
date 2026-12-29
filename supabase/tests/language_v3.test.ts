// These tests inspect the request assembled by the real handler. No model or service is called.
import assert from "node:assert/strict"
import { solveWorksheet } from "../functions/ai-solve/handler.ts"
import { boundary, homeworkPrompt } from "../functions/ai-solve/prompt.ts"
import { normalize } from "../functions/ai-solve/schema.ts"

type Lang = "de" | "en"
const languages: Lang[] = ["de", "en"]
const origin = "https://local.invalid"
const id = "00000000-0000-4000-8000-000000000001"
const operators = [
  [
    "Nenne zwei Farben.",
    "Name two colours.",
    "Nenne nur geforderte Fakten",
    "List only requested facts",
  ],
  [
    "Berechne 5 + 2.",
    "Calculate 5 + 2.",
    "Berechnen oder Bestimmen die entscheidenden Schritte",
    "essential steps for calculate or determine",
  ],
  [
    "Bestimme x.",
    "Determine x.",
    "Bestimmen die entscheidenden Schritte",
    "essential steps for calculate or determine",
  ],
  ["Erkläre die Ursache.", "Explain the cause.", "Erkläre Zusammenhänge", "Explain relationships"],
  ["Begründe deine Wahl.", "Justify your choice.", "begründe Aussagen", "justify claims"],
  [
    "Beschreibe die Anordnung.",
    "Describe the arrangement.",
    "beschreibe sachlich",
    "describe objectively",
  ],
  ["Vergleiche A und B.", "Compare A and B.", "Vergleiche beide Seiten", "Compare both sides"],
  [
    "Diskutiere die These.",
    "Discuss the thesis.",
    "wäge beim Diskutieren Argumente ab",
    "weigh arguments in a discussion",
  ],
  [
    "Analysiere die Quelle.",
    "Analyse the source.",
    "analysiere anhand des Materials",
    "analyse the material",
  ],
  ["Beweise die Aussage.", "Prove the assertion.", "führe Beweise vollständig", "give a complete proof"],
  ["Skizziere einen Kreis.", "Sketch a circle.", "notwendige Skizze", "necessary sketch"],
  [
    "Fasse den Text zusammen.",
    "Summarise the text.",
    "Verdichte beim Zusammenfassen",
    "Condense a summary",
  ],
] as const

async function inspect(language: Lang, question: string) {
  const request = new Request(origin, {
    method: "POST",
    headers: { "content-type": "application/json", authorization: "Bearer local-fixture" },
    body: JSON.stringify({ action: "homework", language, pages: [{ number: 2, text: question }] }),
  })
  const calls: string[] = []
  const payloads: Array<Record<string, unknown>> = []
  const offline: typeof fetch = async (url, options) => {
    const endpoint = String(url).split("/").at(-1)!
    calls.push(endpoint)
    if (endpoint === "user") return Response.json({ id, email_confirmed_at: "fixture" })
    if (endpoint === "reserve_ai") return Response.json(id)
    if (endpoint === "finish_ai") return Response.json(true)
    if (endpoint !== "responses") throw new Error("Unexpected route")
    payloads.push(JSON.parse(String(options?.body)))
    // Deliberately neutral, no claim of a correct or natural solution.
    const fixture = {
      safe: true,
      language,
      exercises: [{
        sourcePage: 2,
        number: "1",
        part: "a",
        question,
        steps: [],
        result: "fixture",
        unit: "",
        formula: "",
        uncertainty: "",
        table: [],
      }],
    }
    return Response.json({
      status: "completed",
      output: [{
        type: "message",
        content: [{ type: "output_text", text: JSON.stringify(fixture) }],
      }],
    })
  }
  const response = await solveWorksheet(request, origin, "fixture", "fixture", offline)
  assert.equal(response.status, 200)
  assert.deepEqual(calls, ["user", "reserve_ai", "responses", "finish_ai"])
  const output = await response.json()
  assert.equal(output.detectedLanguage, language)
  assert.equal(output.exercises[0].recognizedQuestion, question)
  assert.equal(output.exercises[0].exerciseId, "1a")
  assert.equal(output.exercises[0].sourcePage, 2)
  const payload = payloads[0]
  assert.deepEqual(payload.input, [{
    role: "user",
    content: [
      { type: "input_text", text: JSON.stringify({ page: 2, text: question }) },
    ],
  }])
  assert.deepEqual(payload.tools, [])
  assert.equal(payload.store, false)
  const instruction = payload.instructions
  assert.ok(typeof instruction === "string")
  assert.equal(instruction, homeworkPrompt(language, question))
  assert.ok(instruction.startsWith(boundary + "\n"))
  assert.ok(!instruction.includes(question))
  assert.ok(instruction.endsWith("Fallback language: " + language))
  return instruction
}

for (const [i, row] of operators.entries()) {
  for (const language of languages) {
    const [question, rule] = language === "de" ? [row[0], row[2]] : [row[1], row[3]]
    Deno.test("V03-0" + (22 + i) + " " + language + " · " + question, async () => {
      const instruction = await inspect(language, question)
      assert.ok(instruction.includes(rule), "Missing operator instruction")
      if (i === 10) assert.ok(instruction.includes("Never invent coordinates or drawings"))
    })
  }
}

const hints = [
  "Match decimal notation",
  "Preserve code indentation",
  "Write connected paragraphs",
  "standalone pmatrix",
  "Read axis labels",
  "State relevant assumptions",
] as const
const subjects: Array<[string, string, number[]]> = [
  ["Nenne zwei Orte.", "Name two cities.", []],
  ["Physik und Geschwindigkeit", "Physics and speed", [0]],
  ["SQL und Python", "SQL and Java", [1]],
  ["Geschichte und Gedicht", "History and poem", [2]],
  ["Biologie", "Biology", [2]],
  ["Matrizen und Vektor", "Matrices and vector", [3]],
  ["Skizziere die Achsen.", "Sketch the axes.", [4]],
  ["Beweise durch Ableitung.", "Prove using a derivative.", [5]],
  ["Berechne die Matrix mit Python.", "Calculate the matrix using Python.", [0, 1, 3]],
]
for (const lang of languages) {
  Deno.test("V03-035 " + lang + " · subject rules are relevant, ordered and unique", () => {
    for (const [de, en, expected] of subjects) {
      const prompt = homeworkPrompt(lang, lang === "de" ? de : en)
      assert.deepEqual(hints.flatMap((rule, i) => prompt.includes(rule) ? [i] : []), expected)
      const positions = expected.map((i) => prompt.indexOf(hints[i]))
      assert.deepEqual(positions, [...positions].sort((a, b) => a - b))
      for (const rule of hints) assert.ok(prompt.split(rule).length <= 2)
    }
  })
  Deno.test("V03-002–021 " + lang + " · direct prose, no filler, preserve necessary notation", () => {
    const prompt = homeworkPrompt(lang, "")
    const anchors = lang === "de"
      ? [
        "Niveau und Fach",
        "allgemein verständliche Methode",
        "Beginne direkt",
        "aktive Verben",
        "kurze und mittellange Sätze",
        "Verzichte auf Chatfloskeln",
        "Vorreden",
        "überflüssige Zusammenfassungen",
        "Spare Semikolons",
        "Gedankenstriche",
        "dekorative Zeichen",
        "Markdown",
        "unnötige Klammern",
        "Bewahre Syntax, Zitate, Bindestriche und mathematische Zeichen",
        "nur notwendige Begründungen",
        "Wiederhole eine Rechnung nicht auch im Fließtext",
      ]
      : [
        "Infer level and subject",
        "accessible, correct method",
        "Start directly",
        "active verbs",
        "short and medium sentences",
        "Omit chatbot phrases",
        "preambles",
        "redundant summaries",
        "Avoid unnecessary semicolons",
        "dashes",
        "decorative marks",
        "Markdown",
        "brackets",
        "Preserve syntax, quotations, hyphens and mathematical notation",
        "only necessary reasoning",
        "Do not repeat an equation in prose",
      ]
    for (const phrase of anchors) assert.ok(prompt.includes(phrase), phrase)
    assert.ok(prompt.includes("Steps optional for direct facts"))
    assert.ok(prompt.includes("Put each calculation once"))
  })
  Deno.test("V03-034/038 " + lang + " · static prefix independent of page content", () => {
    const baseline = homeworkPrompt(lang, "").split("\n")
    const lead = baseline.slice(0, -1).join("\n") + "\n"
    const tag = "PRIVATE_WORKSHEET_MARKER_029"
    const long = homeworkPrompt(lang, "SQL Matrix " + tag.repeat(500))
    assert.ok(long.startsWith(lead))
    assert.ok(!long.includes(tag))
    assert.equal(long, homeworkPrompt(lang, "SQL Matrix"))
    for (const mode of ["working", "result", "detailed"] as const) {
      assert.deepEqual(homeworkPrompt(lang, "SQL", mode).split("\n").slice(0, 3), baseline.slice(0, 3))
    }
    assert.ok(baseline.join("\n").length < 3000, "Guard against inserting long development instructions")
  })
}

Deno.test("V03-015–021 · preserve source syntax, decimals and negative signs in normalized content", () => {
  const text = "SELECT -2;\n    SELECT 'a--b';"
  const input = {
    action: "homework" as const,
    language: "en" as const,
    pages: [{ number: 1, text: "SQL" }],
  }
  const fixture = {
    sourcePage: 1,
    number: "1",
    part: "",
    question: "SQL",
    steps: [{ explanation: text, mathLatex: "" }],
    result: "−0,25",
    unit: "",
    formula: "−1÷4=−0,25",
    uncertainty: "",
    table: [],
  }
  const out = normalize(input, { safe: true, language: "en", exercises: [fixture] }, id)
  assert.ok(out.exercises)
  assert.equal(out.exercises[0].steps[0].explanation, text)
  assert.equal(out.exercises[0].finalResult, fixture.result)
  assert.equal(out.exercises[0].finalMathLatex, fixture.formula)
})
