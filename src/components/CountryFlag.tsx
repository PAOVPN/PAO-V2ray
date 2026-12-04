import { useEffect, useState } from 'react';
import { countryCodeToFlagEmoji, detectCountryCode } from '../data/vpnServers';

interface CountryFlagProps {
  countryCode: string;
  countryName: string;
  serverName?: string;
  serverHost?: string;
  sizeClass?: string;
}

export function CountryFlag({
  countryCode,
  countryName,
  serverName = '',
  serverHost = '',
  sizeClass = 'w-11 h-11',
}: CountryFlagProps) {
  const resolvedCode = detectCountryCode(serverName, serverHost, countryCode);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    setFailed(false);
  }, [resolvedCode]);

  const emojiFallback = countryCodeToFlagEmoji(resolvedCode);

  return (
    <div
      className={`${sizeClass} rounded-full overflow-hidden shrink-0 border border-[#1F2B38] bg-[#18222D] flex items-center justify-center relative`}
    >
      {resolvedCode && !failed ? (
        <img
          key={resolvedCode}
          src={`https://flagcdn.com/w160/${resolvedCode}.png`}
          alt={`${countryName || resolvedCode.toUpperCase()} flag`}
          referrerPolicy="no-referrer"
          onError={() => setFailed(true)}
          className="w-full h-full object-cover"
        />
      ) : (
        <span className="text-[19px] leading-none" role="img" aria-label={countryName || 'Region'}>
          {emojiFallback}
        </span>
      )}
    </div>
  );
}
