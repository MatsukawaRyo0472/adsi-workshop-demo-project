import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { renderWithProviders } from "@/test/test-utils";

vi.mock("./useAttendance", () => ({
  useTodayStatus: vi.fn(),
  useClockIn: vi.fn(),
  useClockOut: vi.fn(),
}));

vi.mock("./attendance-api", () => ({
  saveMemo: vi.fn(),
}));

import { useClockIn, useClockOut, useTodayStatus } from "./useAttendance";
import { saveMemo } from "./attendance-api";

const mockUseTodayStatus = useTodayStatus as ReturnType<typeof vi.fn>;
const mockUseClockIn = useClockIn as ReturnType<typeof vi.fn>;
const mockUseClockOut = useClockOut as ReturnType<typeof vi.fn>;
const mockSaveMemo = saveMemo as ReturnType<typeof vi.fn>;

// Import after mocks
import { ClockButtons } from "./ClockButtons";

describe("ClockButtons — メモモーダル連携", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockUseTodayStatus.mockReturnValue({
      data: { status: "NOT_CLOCKED_IN", records: [] },
      isLoading: false,
    });
    mockUseClockOut.mockReturnValue({
      mutate: vi.fn(),
      isPending: false,
    });
  });

  it("出勤打刻成功後にメモモーダルが表示される", async () => {
    const mutateFn = vi.fn((_, options) => {
      options?.onSuccess?.({ id: "record-1" });
    });
    mockUseClockIn.mockReturnValue({
      mutate: mutateFn,
      mutateAsync: vi.fn().mockResolvedValue({ id: "record-1" }),
      isPending: false,
    });

    renderWithProviders(<ClockButtons />);

    const clockInButton = screen.getByRole("button", { name: /出勤/ });
    await userEvent.click(clockInButton);

    await waitFor(() => {
      expect(screen.getByText("出勤メモ")).toBeInTheDocument();
    });
  });

  it("退勤打刻成功後にメモモーダルが表示される", async () => {
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "CLOCKED_IN",
        records: [{ id: "record-1", clockIn: "2025-01-15T00:00:00Z", clockOut: null }],
      },
      isLoading: false,
    });
    mockUseClockIn.mockReturnValue({
      mutate: vi.fn(),
      isPending: false,
    });

    const mutateFn = vi.fn((_, options) => {
      options?.onSuccess?.({ id: "record-1" });
    });
    mockUseClockOut.mockReturnValue({
      mutate: mutateFn,
      mutateAsync: vi.fn().mockResolvedValue({ id: "record-1" }),
      isPending: false,
    });

    renderWithProviders(<ClockButtons />);

    const clockOutButton = screen.getByRole("button", { name: /退勤/ });
    await userEvent.click(clockOutButton);

    await waitFor(() => {
      expect(screen.getByText("退勤メモ")).toBeInTheDocument();
    });
  });

  it("メモモーダルでスキップした場合、メモAPIは呼ばれない", async () => {
    const mutateFn = vi.fn((_, options) => {
      options?.onSuccess?.({ id: "record-1" });
    });
    mockUseClockIn.mockReturnValue({
      mutate: mutateFn,
      mutateAsync: vi.fn().mockResolvedValue({ id: "record-1" }),
      isPending: false,
    });

    renderWithProviders(<ClockButtons />);

    const clockInButton = screen.getByRole("button", { name: /出勤/ });
    await userEvent.click(clockInButton);

    await waitFor(() => {
      expect(screen.getByText("出勤メモ")).toBeInTheDocument();
    });

    const skipButton = screen.getByRole("button", { name: "スキップ" });
    await userEvent.click(skipButton);

    expect(mockSaveMemo).not.toHaveBeenCalled();
  });
});
