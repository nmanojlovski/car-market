import {useState} from 'react';
import {BRANDS, COLORS, CURRENCIES, YEARS} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import CarArt from './CarArt.jsx';
import Dropdown from './Dropdown.jsx';
import Field from './Field.jsx';
import {Form, SubmitButton} from './Form.jsx';

// Listing a new car (car is null) or editing one, with a live preview of the car being entered
export default function CarForm({car, onSubmit, onCancel}) {
    const {t, colorName, formatPrice} = useLanguage();
    const [preview, setPreview] = useState({
        brand: car?.brand ?? '',
        model: car?.model ?? '',
        year: car?.year ?? '',
        color: car?.color ?? '',
        price: car?.price ?? '',
        currency: car?.currency ?? 'EUR',
    });

    const name = [preview.year, preview.brand, preview.model].filter(Boolean).join(' ');
    const price = Number(preview.price) > 0 ? formatPrice(preview.price, preview.currency) : '';

    return (
        <Form
            className="form two-columns"
            onChange={event => setPreview(Object.fromEntries(new FormData(event.currentTarget)))}
            onSubmit={values => onSubmit({
                brand: values.brand,
                model: values.model.trim(),
                year: Number(values.year),
                color: values.color,
                price: Number(values.price),
                currency: values.currency,
            })}>
            <h2 className="full">
                {car ? t('carForm.editTitle', {car: `${car.brand} ${car.model}`}) : t('carForm.newTitle')}
            </h2>
            <div className="car-preview full">
                <CarArt color={preview.color || undefined}/>
                <div className="car-preview-text">
                    <strong>{name || t('carForm.yourCar')}</strong>
                    {price && <span className="price">{price}</span>}
                </div>
            </div>
            <Field label={t('carForm.brand')}>
                <Dropdown name="brand" options={BRANDS} defaultValue={car?.brand} placeholder={t('carForm.chooseBrand')}/>
            </Field>
            <Field label={t('carForm.model')}>
                <input name="model" required maxLength={20} defaultValue={car?.model ?? ''}
                       placeholder={t('carForm.modelPlaceholder')}/>
            </Field>
            <Field label={t('carForm.year')}>
                <Dropdown name="year" options={YEARS} defaultValue={car?.year} placeholder={t('carForm.chooseYear')}/>
            </Field>
            <Field label={t('carForm.color')}>
                <Dropdown name="color" options={Object.keys(COLORS).map(color => [color, colorName(color)])}
                          defaultValue={car?.color} placeholder={t('carForm.chooseColor')}/>
            </Field>
            <Field label={t('carForm.price')}>
                <input name="price" type="number" required min={1} step={0.01} defaultValue={car?.price ?? ''}
                       placeholder="0"/>
            </Field>
            <Field label={t('carForm.currency')}>
                <Dropdown name="currency" options={CURRENCIES} defaultValue={car?.currency || 'EUR'}/>
            </Field>
            <div className="form-actions full">
                <SubmitButton>{car ? t('saveChanges') : t('carForm.submitNew')}</SubmitButton>
                <button type="button" className="button secondary" onClick={onCancel}>{t('cancel')}</button>
            </div>
        </Form>
    );
}
