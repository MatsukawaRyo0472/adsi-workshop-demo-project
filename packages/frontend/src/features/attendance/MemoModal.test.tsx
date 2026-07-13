import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { MemoModal } from "./MemoModal";

describe("MemoModal", () => {
  const defaultProps = {
    open: true,
    type: "clock-in" as const,
    onSave: vi.fn(),
    onSkip: vi.fn(),
  };

  it("出勤打刻後にモーダルが表示される", () => {
    render(<MemoModal {...defaultProps} type="clock-in" />);

    expect(screen.getByText("出勤メモ")).toBeInTheDocument();
    expect(
      screen.getByPlaceholderText("メモを入力（任意・200文字以内）"),
    ).toBeInTheDocument();
  });

  it("退勤打刻後にモーダルが表示される", () => {
    render(<MemoModal {...defaultProps} type="clock-out" />);

    expect(screen.getByText("退勤メモ")).toBeInTheDocument();
  });

  it("「保存」ボタンでメモが送信される", async () => {
    const onSave = vi.fn();
    render(<MemoModal {...defaultProps} onSave={onSave} />);

    const textarea = screen.getByPlaceholderText("メモを入力（任意・200文字以内）");
    await userEvent.type(textarea, "電車遅延のため遅刻");

    const saveButton = screen.getByRole("button", { name: "保存" });
    await userEvent.click(saveButton);

    expect(onSave).toHaveBeenCalledWith("電車遅延のため遅刻");
  });

  it("「スキップ」ボタンでメモなしで確定する", async () => {
    const onSkip = vi.fn();
    render(<MemoModal {...defaultProps} onSkip={onSkip} />);

    const skipButton = screen.getByRole("button", { name: "スキップ" });
    await userEvent.click(skipButton);

    expect(onSkip).toHaveBeenCalled();
  });

  it("200文字を超える入力ができない", async () => {
    render(<MemoModal {...defaultProps} />);

    const textarea = screen.getByPlaceholderText("メモを入力（任意・200文字以内）");
    const longText = "あ".repeat(201);
    await userEvent.type(textarea, longText);

    expect((textarea as HTMLTextAreaElement).value.length).toBeLessThanOrEqual(200);
  });

  it("文字数カウンターが表示される", async () => {
    render(<MemoModal {...defaultProps} />);

    const textarea = screen.getByPlaceholderText("メモを入力（任意・200文字以内）");
    await userEvent.type(textarea, "テスト");

    expect(screen.getByText("3/200")).toBeInTheDocument();
  });

  it("open=false のとき表示されない", () => {
    render(<MemoModal {...defaultProps} open={false} />);

    expect(screen.queryByText("出勤メモ")).not.toBeInTheDocument();
  });
});
