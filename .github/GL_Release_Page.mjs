const GL_Text = "Pick the one that best fits your OS!";
const GL_Labels = {
  "Gemini_Windows.exe": "Gemini (Windows)",
  "Gemini_Linux.AppImage": "Gemini (Linux)",
  "latest.json": "Updater file (not a download)",
  "latest_linux.json": "Updater file for Linux (not a download)",
};

const { GITHUB_API_URL, GITHUB_REPOSITORY, GITHUB_SHA, GITHUB_TOKEN, GL_Release_Id, GL_Tag, GL_Title } = process.env;

async function GL_Page_Send(path, method, body) {
  const answer = await fetch(`${GITHUB_API_URL}/repos/${GITHUB_REPOSITORY}/${path}`, {
    method,
    headers: { accept: "application/vnd.github+json", authorization: `Bearer ${GITHUB_TOKEN}` },
    body: body && JSON.stringify(body),
  });
  if (!answer.ok) {
    throw new Error(`${method} ${path}: ${answer.status} ${await answer.text()}`);
  }
  return answer.json();
}

await GL_Page_Send(`releases/${GL_Release_Id}`, "PATCH", { name: GL_Title, body: GL_Text, make_latest: "true" });
for (const asset of await GL_Page_Send(`releases/${GL_Release_Id}/assets?per_page=100`, "GET")) {
  const label = GL_Labels[asset.name];
  if (label) {
    await GL_Page_Send(`releases/assets/${asset.id}`, "PATCH", { label });
    console.log(`${asset.name}: ${label}`);
  }
}
try {
  await GL_Page_Send(`git/refs/tags/${GL_Tag}`, "PATCH", { sha: GITHUB_SHA, force: true });
  console.log(`${GL_Tag} moved to ${GITHUB_SHA}`);
} catch (error) {
  console.log(`::warning::${GL_Tag} still points at an older commit: ${error.message}`);
}
