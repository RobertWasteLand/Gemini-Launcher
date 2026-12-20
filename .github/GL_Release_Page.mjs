const GL_Text = "Please Get The Correct Version For Your OS!";
const GL_Labels = {
  "Gemini_Windows.exe": "Gemini (Windows)",
  "Gemini_Linux.AppImage": "Gemini (Linux)",
  "latest.json": "Updater file (not a download)",
  "latest_linux.json": "Updater file for Linux (not a download)",
};

const { GITHUB_API_URL, GITHUB_REPOSITORY, GITHUB_TOKEN, GL_Release_Id } = process.env;

async function GL_Page_Send(path, method, body) {
  const answer = await fetch(`${GITHUB_API_URL}/repos/${GITHUB_REPOSITORY}/releases/${path}`, {
    method,
    headers: { accept: "application/vnd.github+json", authorization: `Bearer ${GITHUB_TOKEN}` },
    body: body && JSON.stringify(body),
  });
  if (!answer.ok) {
    throw new Error(`${method} ${path}: ${answer.status} ${await answer.text()}`);
  }
  return answer.json();
}

await GL_Page_Send(GL_Release_Id, "PATCH", { body: GL_Text });
for (const asset of await GL_Page_Send(`${GL_Release_Id}/assets?per_page=100`, "GET")) {
  const label = GL_Labels[asset.name];
  if (label) {
    await GL_Page_Send(`assets/${asset.id}`, "PATCH", { label });
    console.log(`${asset.name}: ${label}`);
  }
}
