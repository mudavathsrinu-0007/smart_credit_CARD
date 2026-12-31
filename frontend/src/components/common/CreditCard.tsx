import React from 'react';
import type { CardType } from '../../types/application';
import { formatUsd } from '../../utils/formatters';

interface CreditCardProps {
  cardType: CardType;
  maskedCardNumber: string;
  creditLimit: number;
  cardholderName?: string;
}

const CARD_STYLES: Record<CardType, string> = {
  PLATINUM: 'from-[#0a1628] via-[#17345e] to-[#234b82] border-[#c9a227]/50',
  GOLD: 'from-[#2c2208] via-[#6e5411] to-[#9a781c] border-[#e0b841]/60',
  VISA: 'from-[#0f2342] via-[#1e3a6d] to-[#295294] border-slate-300/30',
};

export const CreditCard: React.FC<CreditCardProps> = ({
  cardType,
  maskedCardNumber,
  creditLimit,
  cardholderName,
}) => {
  return (
    <div
      className={`relative overflow-hidden rounded-2xl border bg-gradient-to-br p-6 text-white shadow-lg ${CARD_STYLES[cardType]}`}
    >
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold tracking-widest text-[#e0b841] uppercase">
          SmartCredit
        </span>
        <span className="rounded-full bg-white/15 px-3 py-1 text-xs font-bold tracking-wider">
          {cardType}
        </span>
      </div>

      <div className="mt-8">
        <p className="text-xs text-slate-300 uppercase">Synthetic Card Number</p>
        <p className="mt-1 font-mono text-xl tracking-widest">
          {maskedCardNumber}
        </p>
      </div>

      <div className="mt-6 flex items-end justify-between">
        <div>
          <p className="text-xs text-slate-300 uppercase">Approved Limit</p>
          <p className="text-lg font-bold">{formatUsd(creditLimit)}</p>
        </div>
        {cardholderName ? (
          <div className="text-right">
            <p className="text-xs text-slate-300 uppercase">Cardholder</p>
            <p className="text-sm font-semibold tracking-wide">
              {cardholderName}
            </p>
          </div>
        ) : (
          <span className="text-xs font-medium text-slate-200">
            Demo Issuance Only
          </span>
        )}
      </div>
    </div>
  );
};
