import React from 'react';

interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'outline';
  isLoading?: boolean;
}

export const Button: React.FC<ButtonProps> = ({
  children,
  variant = 'primary',
  isLoading = false,
  disabled,
  className = '',
  type = 'button',
  ...props
}) => {
  const base =
    'inline-flex items-center justify-center rounded-lg px-5 py-2.5 text-sm font-semibold transition-colors focus:outline-none focus:ring-2 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60';

  const variants: Record<'primary' | 'secondary' | 'outline', string> = {
    primary:
      'bg-[#0f2342] text-white hover:bg-[#17345e] focus:ring-[#0f2342]',
    secondary:
      'bg-[#c9a227] text-[#0a1628] hover:bg-[#e0b841] focus:ring-[#c9a227]',
    outline:
      'border border-slate-300 bg-white text-slate-800 hover:bg-slate-50 focus:ring-slate-400',
  };

  return (
    <button
      type={type}
      disabled={disabled || isLoading}
      className={`${base} ${variants[variant]} ${className}`}
      {...props}
    >
      {isLoading ? (
        <span className="inline-flex items-center gap-2">
          <span
            className="h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
            aria-hidden="true"
          />
          <span>Processing...</span>
        </span>
      ) : (
        children
      )}
    </button>
  );
};
