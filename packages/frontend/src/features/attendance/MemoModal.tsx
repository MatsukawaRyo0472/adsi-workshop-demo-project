"use client";

import { useState } from "react";

const MEMO_MAX_LENGTH = 200;

interface MemoModalProps {
  open: boolean;
  type: "clock-in" | "clock-out";
  onSave: (memo: string) => void;
  onSkip: () => void;
}

export function MemoModal({ open, type, onSave, onSkip }: MemoModalProps) {
  const [memo, setMemo] = useState("");

  if (!open) return null;

  const title = type === "clock-in" ? "出勤メモ" : "退勤メモ";

  const handleSave = () => {
    onSave(memo);
    setMemo("");
  };

  const handleSkip = () => {
    onSkip();
    setMemo("");
  };

  return (
    <div role="dialog" aria-modal="true">
      <h2>{title}</h2>
      <textarea
        value={memo}
        onChange={(e) => {
          if (e.target.value.length <= MEMO_MAX_LENGTH) {
            setMemo(e.target.value);
          }
        }}
        placeholder="メモを入力（任意・200文字以内）"
        maxLength={MEMO_MAX_LENGTH}
      />
      <span>{memo.length}/{MEMO_MAX_LENGTH}</span>
      <div>
        <button type="button" onClick={handleSkip}>
          スキップ
        </button>
        <button type="button" onClick={handleSave}>
          保存
        </button>
      </div>
    </div>
  );
}
