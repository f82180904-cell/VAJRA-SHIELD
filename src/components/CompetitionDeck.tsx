import React, { useState } from 'react';
import { PRESENTATION_SLIDES, PresentationSlide } from '../data/presentationSlides';
import { Presentation, ChevronLeft, ChevronRight, Award, Shield, CheckCircle2, Cpu, Database, BrainCircuit, Sparkles, Activity } from 'lucide-react';

interface CompetitionDeckProps {
  onSwitchToLiveDemo?: () => void;
}

export const CompetitionDeck: React.FC<CompetitionDeckProps> = ({ onSwitchToLiveDemo }) => {
  const [currentSlideIndex, setCurrentSlideIndex] = useState(0);
  const slide = PRESENTATION_SLIDES[currentSlideIndex];

  const handleNext = () => {
    if (currentSlideIndex < PRESENTATION_SLIDES.length - 1) {
      setCurrentSlideIndex(currentSlideIndex + 1);
    }
  };

  const handlePrev = () => {
    if (currentSlideIndex > 0) {
      setCurrentSlideIndex(currentSlideIndex - 1);
    }
  };

  const getAccentBadge = (accent: PresentationSlide['accent']) => {
    switch (accent) {
      case 'red':
        return 'bg-rose-500/20 text-rose-300 border-rose-500/40';
      case 'cyan':
        return 'bg-cyan-500/20 text-cyan-300 border-cyan-500/40';
      case 'blue':
        return 'bg-blue-500/20 text-blue-300 border-blue-500/40';
      case 'amber':
        return 'bg-amber-500/20 text-amber-300 border-amber-500/40';
      case 'emerald':
        return 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40';
    }
  };

  return (
    <div className="flex flex-col gap-4 bg-[#0a0c10] border border-[#1f2937] rounded-lg p-4 sm:p-6 shadow-2xl max-w-[1920px] mx-auto w-full">
      
      {/* Top Deck Navigation Controls */}
      <div className="flex flex-wrap items-center justify-between gap-3 pb-4 border-b border-[#1f2937]">
        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded bg-[#111827] border border-[#1f2937] text-blue-400">
            <Presentation className="w-6 h-6" />
          </div>
          <div>
            <h2 className="text-base sm:text-lg font-mono-code font-bold text-white flex items-center gap-2">
              National Defense Hackathon &amp; Military Evaluation Pitch Deck
            </h2>
            <p className="text-xs text-slate-400 font-mono-code">
              5-Slide Official Competition Presentation Format | AI-KAVACH v3.0
            </p>
          </div>
        </div>

        {/* Slide Selector Buttons */}
        <div className="flex items-center gap-2">
          <div className="flex items-center bg-[#111827] border border-[#1f2937] rounded p-1 text-xs font-mono-code">
            {PRESENTATION_SLIDES.map((s, idx) => (
              <button
                key={s.id}
                onClick={() => setCurrentSlideIndex(idx)}
                className={`px-3 py-1 rounded transition ${
                  currentSlideIndex === idx
                    ? 'bg-[#1f2937] text-white font-bold border border-[#374151]'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                Slide {s.number}
              </button>
            ))}
          </div>

          <div className="flex items-center gap-1">
            <button
              onClick={handlePrev}
              disabled={currentSlideIndex === 0}
              className="p-1.5 rounded bg-[#111827] border border-[#1f2937] text-slate-300 disabled:opacity-30 hover:bg-[#1f2937] transition"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              onClick={handleNext}
              disabled={currentSlideIndex === PRESENTATION_SLIDES.length - 1}
              className="p-1.5 rounded bg-[#111827] border border-[#1f2937] text-slate-300 disabled:opacity-30 hover:bg-[#1f2937] transition"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>

      {/* Active Slide Canvas */}
      <div className="bg-[#050608] border border-[#1f2937] rounded-lg p-6 sm:p-8 flex flex-col gap-6 shadow-2xl relative overflow-hidden min-h-[500px]">
        
        {/* Slide Header & Number */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-[#1f2937]">
          <div>
            <div className="flex items-center gap-2 mb-1.5">
              <span className={`text-[10px] font-mono-code font-bold px-2 py-0.5 rounded border ${getAccentBadge(slide.accent)}`}>
                {slide.tag}
              </span>
              <span className="text-xs text-slate-500 font-mono-code">
                INDIAN ARMED FORCES DEFENSE INNOVATION
              </span>
            </div>
            <h1 className="text-xl sm:text-2xl font-mono-code font-bold text-white tracking-wide">
              {slide.title}
            </h1>
            <p className="text-sm text-blue-400 font-mono-code mt-0.5">
              {slide.subtitle}
            </p>
          </div>

          <div className="text-right">
            <span className="text-4xl sm:text-5xl font-mono-code font-bold text-slate-800 select-none">
              {slide.number}<span className="text-xl text-slate-700">/05</span>
            </span>
          </div>
        </div>

        {/* 3-Pillar Key Highlights Grid */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {slide.keyHighlights.map((hl, i) => (
            <div
              key={i}
              className="p-4 rounded bg-[#0a0c10] border border-[#1f2937] hover:border-slate-700 transition flex flex-col justify-between"
            >
              <div>
                <h3 className="text-sm font-mono-code font-bold text-slate-100 flex items-center gap-2">
                  <span className="w-2 h-2 rounded-full bg-blue-400"></span>
                  {hl.heading}
                </h3>
                <p className="text-xs text-slate-300 font-mono-code mt-2 leading-relaxed">
                  {hl.description}
                </p>
              </div>

              {hl.stat && (
                <div className="mt-4 pt-2 border-t border-[#1f2937]">
                  <span className="text-[11px] font-mono-code font-bold text-blue-300 bg-[#111827] px-2 py-1 rounded border border-[#1f2937] block text-center">
                    {hl.stat}
                  </span>
                </div>
              )}
            </div>
          ))}
        </div>

        {/* Bullet Points Discussion */}
        <div className="p-4 rounded bg-[#0a0c10] border border-[#1f2937]">
          <h4 className="text-xs font-mono-code font-bold uppercase tracking-wider text-slate-300 mb-2.5">
            Operational Evaluation &amp; Strategic Value
          </h4>
          <ul className="space-y-2 text-xs text-slate-300 font-mono-code leading-relaxed">
            {slide.bulletPoints.map((bp, i) => (
              <li key={i} className="flex items-start gap-2">
                <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
                <span>{bp}</span>
              </li>
            ))}
          </ul>
        </div>

        {/* Bottom Takeaway Callout */}
        <div className="mt-auto p-4 rounded bg-[#111827] border border-[#1f2937] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <Sparkles className="w-5 h-5 text-blue-400 shrink-0" />
            <div>
              <span className="text-[10px] uppercase font-mono-code font-semibold text-blue-400 block">
                Military Leadership Core Takeaway
              </span>
              <p className="text-xs font-mono-code text-slate-200 font-medium">
                &ldquo;{slide.takeaway}&rdquo;
              </p>
            </div>
          </div>

          {onSwitchToLiveDemo && currentSlideIndex === 4 && (
            <button
              onClick={onSwitchToLiveDemo}
              className="px-4 py-2 bg-[#1f2937] hover:bg-[#374151] text-white rounded text-xs font-mono-code font-bold uppercase tracking-wider border border-[#374151] shrink-0 transition"
            >
              LAUNCH LIVE SYSTEM DEMO &rarr;
            </button>
          )}
        </div>

      </div>

    </div>
  );
};
