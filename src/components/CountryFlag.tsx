import { useState } from 'react';

interface CountryFlagProps {
  countryCode: string;
  countryName: string;
  sizeClass?: string;
}

export function CountryFlag({
  countryCode,
  countryName,
  sizeClass = 'w-11 h-11',
}: CountryFlagProps) {
  const [failed, setFailed] = useState(false);
  const normalizedCode = (countryCode || 'th').toLowerCase();

  return (
    <div
      className={`${sizeClass} rounded-full overflow-hidden shrink-0 border border-[#1F2B38] bg-[#18222D] flex items-center justify-center relative`}
    >
      {!failed ? (
        <img
          src={`https://flagcdn.com/w160/${normalizedCode}.png`}
          alt={`${countryName} flag`}
          referrerPolicy="no-referrer"
          onError={() => setFailed(true)}
          className="w-full h-full object-cover"
        />
      ) : (
        <span className="text-[11px] font-bold uppercase tracking-wider text-[#00B8D4]">
          {normalizedCode}
        </span>
      )}
    </div>
  );
}
