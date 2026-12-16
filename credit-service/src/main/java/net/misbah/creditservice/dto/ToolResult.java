package net.misbah.creditservice.dto;

/** Resultat renvoye aux outils MCP (lisible par le chatbot). */
public record ToolResult(boolean success, String reference, String message) {
}
