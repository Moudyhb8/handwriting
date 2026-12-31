"use strict";

document.documentElement.classList.add("js");

const menu = document.querySelector(".menu");
const nav = document.querySelector("nav");
const setMenu = open => menu.setAttribute("aria-expanded", String(open));

menu.addEventListener("click", () => {
  const opening = menu.getAttribute("aria-expanded") !== "true";
  setMenu(opening);
  if (opening) nav.querySelector("a").focus({preventScroll: true});
});
document.addEventListener("click", event => {
  if (!menu.contains(event.target)) setMenu(false);
});
document.addEventListener("focusin", event => {
  if (!menu.contains(event.target) && !nav.contains(event.target)) setMenu(false);
});
document.addEventListener("keydown", event => {
  if (event.key === "Escape" && menu.getAttribute("aria-expanded") === "true") {
    setMenu(false);
    menu.focus();
  }
});

const styles = document.querySelectorAll("[data-style]");
styles.forEach(button => button.addEventListener("click", () => {
  document.querySelector(".scene").classList.toggle("typed", button.dataset.style === "typed");
  styles.forEach(option => option.setAttribute("aria-pressed", String(option === button)));
}));

const slider = document.querySelector(".comparison input");
function positionDivider() {
  slider.parentElement.style.setProperty("--split", slider.value + "%");
  slider.setAttribute("aria-valuetext", slider.value + "%");
}
slider.addEventListener("input", positionDivider);
window.addEventListener("pageshow", positionDivider);

document.querySelectorAll("dialog").forEach(dialog => {
  dialog.querySelector(".close").addEventListener("click", () => dialog.close());
  dialog.addEventListener("click", event => {
    if (event.target !== dialog) return;
    const rect = dialog.getBoundingClientRect();
    if (event.clientX < rect.left || event.clientX > rect.right ||
        event.clientY < rect.top || event.clientY > rect.bottom) dialog.close();
  });
});

const viewer = document.querySelector("#viewer");
document.querySelectorAll(".screens a").forEach(link => {
  link.addEventListener("click", event => {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    const screen = link.querySelector("img").cloneNode();
    screen.loading = "eager";
    viewer.querySelector(".zoom").replaceChildren(screen);
    viewer.querySelector("h2").textContent = screen.alt;
    viewer.showModal();
  });
});

// The browser sample uses a local font. No profile, file input or storage.
const demo = document.querySelector("#demo");
const draft = demo.querySelector("textarea");
const sheet = demo.querySelector("select");
const canvas = demo.querySelector("canvas");
const ctx = canvas.getContext("2d");
const save = demo.querySelector("#save");

function wrapText(text, width) {
  const lines = [];
  for (const paragraph of text.split("\n")) {
    let line = "";
    for (const word of paragraph.split(/\s+/)) {
      if (line && ctx.measureText(line + " " + word).width > width) {
        lines.push(line);
        line = "";
      }
      if (line) line += " ";
      for (const character of word) {
        if (ctx.measureText(line + character).width > width) {
          lines.push(line);
          line = "";
        }
        line += character;
      }
    }
    lines.push(line);
  }
  return lines;
}

function render() {
  save.disabled = !draft.value.trim();
  const text = draft.value.trim().replace(/\n{3,}/g, "\n\n");
  const width = canvas.width;
  const font = "500 60px Caveat, cursive";
  ctx.font = font;
  const lines = wrapText(text, width - 116);
  const height = Math.max(440, lines.length * 86 + 96);
  if (canvas.height !== height) canvas.height = height;
  ctx.fillStyle = "#fffefa";
  ctx.fillRect(0, 0, width, height);
  if (sheet.value !== "plain") {
    const grid = sheet.value === "grid";
    ctx.fillStyle = "#d3dff1";
    for (let y = grid ? 5 : 48; y < height; y += grid ? 43 : 86) {
      ctx.fillRect(0, y, width, 2);
    }
    if (grid) {
      for (let x = 0; x < width; x += 43) ctx.fillRect(x, 0, 2, height);
    }
  }
  ctx.font = font;
  ctx.fillStyle = demo.querySelector("input:checked").value;
  lines.forEach((line, i) => ctx.fillText(line, 58, 122 + i * 86));
}

document.querySelector("#try").addEventListener("click", () => {
  demo.showModal();
  draft.select();
  render();
  document.fonts.ready.then(render);
});
demo.addEventListener("input", render);
demo.querySelector("#reset").addEventListener("click", () => {
  draft.value = draft.defaultValue;
  sheet.selectedIndex = 0;
  demo.querySelector("input").checked = true;
  render();
  draft.select();
});
save.addEventListener("click", () => {
  canvas.toBlob(blob => {
    if (!blob) return;
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = "Handwriting.png";
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 5000);
  });
});
