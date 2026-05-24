import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { PageHeader } from '../components/PageHeader';
import { Section } from '../components/Section';
import type { ModelInfo } from '../types/domain';

export function MetricsPage() {
  const [modelInfo, setModelInfo] = useState<ModelInfo | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.modelInfo().then(setModelInfo).catch((exception) => setError(exception instanceof Error ? exception.message : 'Не удалось загрузить метрики'));
  }, []);

  return (
    <>
      <PageHeader eyebrow="Сервис" title="Состояние рекомендаций" />
      <Section title="Готовность подборок" subtitle="Короткая сводка о том, насколько система готова подбирать фильмы прямо сейчас.">
        {modelInfo && (
          <div className="metricGrid">
            <MetricCard label="Персонализация" value={modelInfo.runtime?.onnxAvailable ? 'Активна' : 'Базовая'} />
            <MetricCard label="Фильмов в памяти" value={String(modelInfo.runtime?.movieLensMetadataCount ?? 0)} />
            <MetricCard label="Обновлений сегодня" value={`${modelInfo.poiskKino?.apiCallsToday ?? 0}/${modelInfo.poiskKino?.dailyLimit ?? 200}`} />
            <MetricCard label="Сохранённых поисков" value={String(modelInfo.poiskKino?.queryCacheEntries ?? 0)} />
          </div>
        )}
        {error && <div className="emptyState">{error}</div>}
      </Section>
    </>
  );
}

function MetricCard({ label, value }: { label: string; value: string }) {
  return (
    <div className="metricCard">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}
