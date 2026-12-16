package net.misbah.creditservice.dto;

import java.util.List;

public record ToolListResult(boolean success, String message, List<CreditRequestView> requests) {
}
