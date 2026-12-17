import { useI18n } from '@/shared/hooks/useI18n';

type Props = {
    title: string
    optional?: boolean
    description?: string
    children: React.ReactNode
    className?: string
}

export const FieldSection = ({ title, optional, description, children, className = 'mb-5' }: Props) => {
    const { t } = useI18n();
    return (
        <div className={className}>
            <div className='d-flex align-items-center gap-2 mb-2'>
                <label className='fw-bold' style={{ fontSize: '1rem' }}>
                    {title.toUpperCase()}
                </label>
                {optional && <span className='text-uppercase text-muted small'>{t('common.optional')}</span>}
            </div>
            {children}
            {description && (
                <p className='text-muted mt-3 mb-0' style={{ fontSize: '0.98rem' }}>
                    {description}
                </p>
            )}
        </div>
    );
}
