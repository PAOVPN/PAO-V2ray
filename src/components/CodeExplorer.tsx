import { useState } from 'react';
import { Check, Copy, Download, FileCode2, FolderOpen } from 'lucide-react';
import { ANDROID_PROJECT_FILES, AndroidProjectFile } from '../data/androidProjectFiles';

interface CodeExplorerProps {
  activeFilePath: string;
  onSelectFile: (path: string) => void;
}

const FILE_GROUPS: AndroidProjectFile['group'][] = [
  'VPN Engine Core',
  'Kotlin Source',
  'Gradle & Build',
  'Manifest & Resources',
  'GitHub Actions & Config',
];

export function CodeExplorer({ activeFilePath, onSelectFile }: CodeExplorerProps) {
  const [copiedPath, setCopiedPath] = useState<string | null>(null);

  const activeFile: AndroidProjectFile =
    ANDROID_PROJECT_FILES.find((f) => f.path === activeFilePath) ?? ANDROID_PROJECT_FILES[0];

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopiedPath(activeFile.path);
      setTimeout(() => setCopiedPath(null), 1800);
    } catch {
      // Clipboard blocked in restricted frame
    }
  };

  const handleDownloadFile = () => {
    const blob = new Blob([activeFile.content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = activeFile.path.split('/').pop() || 'file.txt';
    a.click();
    URL.revokeObjectURL(url);
  };

  const lines = activeFile.content.split('\n');

  return (
    <div className="flex flex-col lg:flex-row h-full min-h-[720px] rounded-2xl border border-[#1F2B38] bg-[#0B1015] overflow-hidden">
      {/* Left Project Tree */}
      <aside className="w-full lg:w-72 shrink-0 border-b lg:border-b-0 lg:border-r border-[#1F2B38] bg-[#0D131A] p-4 flex flex-col justify-between overflow-y-auto dark-scroll max-h-[340px] lg:max-h-[790px]">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-200 mb-3">
            <FolderOpen className="w-4 h-4 text-[#00E676] shrink-0" />
            <span>PAO-V2Ray-NET ({ANDROID_PROJECT_FILES.length} files)</span>
          </div>

          <div className="space-y-4">
            {FILE_GROUPS.map((group) => {
              const groupFiles = ANDROID_PROJECT_FILES.filter((f) => f.group === group);
              return (
                <div key={group}>
                  <div className="text-[11px] font-semibold text-slate-500 px-2 mb-1.5">
                    {group}
                  </div>
                  <div className="space-y-1 font-mono text-xs">
                    {groupFiles.map((file) => {
                      const isActive = file.path === activeFile.path;
                      return (
                        <button
                          key={file.path}
                          type="button"
                          onClick={() => onSelectFile(file.path)}
                          className={`w-full flex items-center gap-2 px-2.5 py-1.5 rounded-lg text-left transition-colors ${
                            isActive
                              ? 'bg-[#131B24] text-[#00E676] border border-[#1F2B38]'
                              : 'text-slate-400 hover:text-slate-200 hover:bg-[#131B24]/60 border border-transparent'
                          }`}
                        >
                          <FileCode2
                            className={`w-3.5 h-3.5 shrink-0 ${
                              isActive ? 'text-[#00E676]' : 'text-slate-500'
                            }`}
                          />
                          <span className="truncate">{file.name}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        <div className="mt-6 pt-4 border-t border-[#1F2B38] space-y-2 text-xs text-slate-400">
          <div className="flex justify-between">
            <span>Package</span>
            <span className="font-mono text-slate-200">com.pao.v2raynet</span>
          </div>
          <div className="flex justify-between">
            <span>Min / Target SDK</span>
            <span className="font-mono text-slate-200">24 / 34</span>
          </div>
          <div className="flex justify-between">
            <span>Gradle / Java</span>
            <span className="font-mono text-[#00B8D4]">8.9 / JDK 17</span>
          </div>
          <div className="flex justify-between">
            <span>Network &amp; Cache</span>
            <span className="font-mono text-[#00E676]">OkHttp + Gson</span>
          </div>
        </div>
      </aside>

      {/* Right Code Viewer */}
      <div className="flex-1 flex flex-col min-w-0 bg-[#0B1015]">
        {/* File Header */}
        <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3 border-b border-[#1F2B38] bg-[#131B24]">
          <div className="min-w-0">
            <div className="text-sm font-semibold text-slate-100 font-mono truncate">
              {activeFile.path}
            </div>
            <p className="text-xs text-slate-400 truncate mt-0.5">{activeFile.summary}</p>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleCopy}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-[#0B1015] border border-[#1F2B38] text-slate-200 hover:border-[#00E676]/50 hover:text-[#00E676] transition-colors whitespace-nowrap"
            >
              {copiedPath === activeFile.path ? (
                <>
                  <Check className="w-3.5 h-3.5 text-[#00E676]" />
                  <span>Copied</span>
                </>
              ) : (
                <>
                  <Copy className="w-3.5 h-3.5" />
                  <span>Copy Code</span>
                </>
              )}
            </button>

            <button
              type="button"
              onClick={handleDownloadFile}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-[#00E676] text-[#0B1015] hover:bg-[#00E676]/90 transition-colors whitespace-nowrap"
            >
              <Download className="w-3.5 h-3.5" />
              <span>Save File</span>
            </button>
          </div>
        </div>

        {/* Source Code Lines */}
        <div className="flex-1 overflow-auto dark-scroll p-4 max-h-[710px]">
          <table className="w-full border-collapse font-mono text-[12px] leading-[1.6]">
            <tbody>
              {lines.map((line, idx) => (
                <tr key={idx} className="hover:bg-[#131B24]/70">
                  <td className="select-none pr-4 text-right text-slate-600 tabular-nums align-top w-10">
                    {idx + 1}
                  </td>
                  <td className="text-slate-200 whitespace-pre">{line || ' '}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
