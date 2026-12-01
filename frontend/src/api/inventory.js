import { apiFetch, apiSend, apiSendForm, readJson } from '../api.js'

// Tool types (/tool-types)

export async function getToolTypes() {
  return readJson(await apiFetch('/tool-types'))
}

// toolType: { name, dailyRate, requiresCertification, category }
export async function createToolType(toolType) {
  return readJson(await apiSend('/tool-types', 'POST', toolType))
}

export async function updateToolType(id, toolType) {
  return readJson(await apiSend(`/tool-types/${id}`, 'PUT', toolType))
}

export async function deleteToolType(id) {
  return readJson(await apiSend(`/tool-types/${id}`, 'DELETE'))
}

// file: a File from an <input type="file">. Returns the updated tool type, with its imageName.
export async function uploadToolTypeImage(id, file) {
  const form = new FormData()
  form.append('file', file)
  return readJson(await apiSendForm(`/tool-types/${id}/image`, form))
}

// Shown for a tool type with no uploaded image (imageName is null); the file is public/images/default.png.
export const DEFAULT_IMAGE_NAME = 'default.png'

// Tools (/tools)

export async function getTools() {
  return readJson(await apiFetch('/tools'))
}

// tool: { typeId, serialNumber, status, condition }
export async function createTool(tool) {
  return readJson(await apiSend('/tools', 'POST', tool))
}

export async function updateTool(id, tool) {
  return readJson(await apiSend(`/tools/${id}`, 'PUT', tool))
}

export async function deleteTool(id) {
  return readJson(await apiSend(`/tools/${id}`, 'DELETE'))
}
