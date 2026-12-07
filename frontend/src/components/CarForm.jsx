import {useEffect, useRef, useState} from 'react';
import {BRANDS, COLORS, CURRENCIES, FUEL_TYPES, TRANSMISSIONS, YEARS} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import {MAX_PHOTOS, shrinkPhoto} from '../photos.js';
import CarArt from './CarArt.jsx';
import Dropdown from './Dropdown.jsx';
import Field, {RequiredLegend} from './Field.jsx';
import {Form, SubmitButton} from './Form.jsx';
import Price from './Price.jsx';
import PromotionOptions from './PromotionOptions.jsx';

let nextPhotoKey = 0;

function optionalNumber(value) {
    return value === '' || value === undefined ? null : Number(value);
}

function PhotoTile({src, cover, coverLabel, removeLabel, onRemove}) {
    return (
        <div className="photo-tile">
            <img src={src} alt=""/>
            {cover && <span className="cover-tag">{coverLabel}</span>}
            <button type="button" className="remove" aria-label={removeLabel} title={removeLabel} onClick={onRemove}>×</button>
        </div>
    );
}

// Listing a new car (car is null) or editing one, with a live preview of the car being entered.
// Photo changes are kept here and handed to onSubmit together with the car's fields, so that nothing is
// saved until the form is saved, and Cancel really cancels. Every car needs at least one photo.
export default function CarForm({car, onSubmit, onCancel}) {
    const {t, colorName, municipalityOptions} = useLanguage();
    const [preview, setPreview] = useState({
        brand: car?.brand ?? '',
        model: car?.model ?? '',
        year: car?.year ?? '',
        color: car?.color ?? '',
        price: car?.price ?? '',
        currency: car?.currency ?? 'EUR',
    });
    // Photos the car already has and that stay, and new ones (shrunk, waiting to be uploaded)
    const [keptPhotoIds, setKeptPhotoIds] = useState(car?.photoIds ?? []);
    // Where each of the car's saved photos is loaded from, by id
    const savedPhotos = new Map((car?.photos ?? []).map(photo => [photo.id, photo]));
    const [newPhotos, setNewPhotos] = useState([]);
    const [photoError, setPhotoError] = useState(null);
    const [preparing, setPreparing] = useState(false);
    const newPhotosRef = useRef(newPhotos);
    newPhotosRef.current = newPhotos;
    const photosRef = useRef(null);

    // Free the memory used by the previews of not-yet-uploaded photos when the form closes
    useEffect(() => () => newPhotosRef.current.forEach(photo => URL.revokeObjectURL(photo.url)), []);

    const photoCount = keptPhotoIds.length + newPhotos.length;
    const coverSrc = keptPhotoIds.length ? savedPhotos.get(keptPhotoIds[0])?.url : newPhotos[0]?.url;
    const name = [preview.year, preview.brand, preview.model].filter(Boolean).join(' ');

    async function addPhotos(event) {
        const files = [...event.target.files];
        event.target.value = ''; // so that choosing the same file again still counts as a change
        setPhotoError(null);
        if (photoCount + files.length > MAX_PHOTOS) {
            setPhotoError(t('carForm.tooManyPhotos', {max: MAX_PHOTOS}));
            return;
        }
        setPreparing(true);
        const added = [];
        for (const file of files) {
            try {
                const blob = await shrinkPhoto(file);
                added.push({key: `new-${nextPhotoKey++}`, blob, url: URL.createObjectURL(blob)});
            } catch {
                setPhotoError(t('carForm.photoUnreadable', {name: file.name}));
            }
        }
        setNewPhotos(current => [...current, ...added]);
        setPreparing(false);
    }

    function removeNewPhoto(key) {
        const photo = newPhotos.find(candidate => candidate.key === key);
        if (photo) {
            URL.revokeObjectURL(photo.url);
        }
        setNewPhotos(current => current.filter(candidate => candidate.key !== key));
    }

    function handleSubmit(values) {
        if (photoCount === 0) {
            setPhotoError(t('carForm.photoRequired'));
            photosRef.current?.scrollIntoView({behavior: 'smooth', block: 'center'});
            return undefined;
        }
        return onSubmit({
            brand: values.brand,
            model: values.model.trim(),
            year: Number(values.year),
            color: values.color,
            price: Number(values.price),
            currency: values.currency,
            mileage: Number(values.mileage),
            fuelType: values.fuelType,
            transmission: values.transmission,
            engineSize: optionalNumber(values.engineSize),
            power: optionalNumber(values.power),
            description: values.description.trim() || null,
            municipality: values.municipality,
        }, {
            removedPhotoIds: (car?.photoIds ?? []).filter(photoId => !keptPhotoIds.includes(photoId)),
            newPhotos: newPhotos.map(photo => photo.blob),
        }, {
            highlighted: values.promoteHighlighted === 'on',
            sponsored: values.promoteSponsored === 'on',
        });
    }

    return (
        <Form
            className="form two-columns"
            onChange={event => setPreview(Object.fromEntries(new FormData(event.currentTarget)))}
            onSubmit={handleSubmit}>
            <h2 className="full">
                {car ? t('carForm.editTitle', {car: `${car.brand} ${car.model}`}) : t('carForm.newTitle')}
            </h2>
            <div className="car-preview full">
                {coverSrc ? <img className="preview-photo" src={coverSrc} alt=""/> : <CarArt color={preview.color || undefined}/>}
                <div className="car-preview-text">
                    <strong>{name || t('carForm.yourCar')}</strong>
                    {Number(preview.price) > 0 && <Price price={preview.price} currency={preview.currency}/>}
                </div>
            </div>

            <RequiredLegend/>
            <Field label={t('carForm.brand')} required>
                <Dropdown name="brand" options={BRANDS} defaultValue={car?.brand} placeholder={t('carForm.chooseBrand')}/>
            </Field>
            <Field label={t('carForm.model')} required>
                <input name="model" required maxLength={20} defaultValue={car?.model ?? ''}
                       placeholder={t('carForm.modelPlaceholder')}/>
            </Field>
            <Field label={t('carForm.year')} required>
                <Dropdown name="year" options={YEARS} defaultValue={car?.year} placeholder={t('carForm.chooseYear')}/>
            </Field>
            <Field label={t('carForm.mileage')} required>
                <input name="mileage" type="number" required min={0} max={2000000} step={1} inputMode="numeric"
                       defaultValue={car?.mileage ?? ''} placeholder="0"/>
            </Field>
            <Field label={t('carForm.fuel')} required>
                <Dropdown name="fuelType" options={FUEL_TYPES.map(fuel => [fuel, t(`fuel.${fuel}`)])}
                          defaultValue={car?.fuelType} placeholder={t('carForm.chooseFuel')}/>
            </Field>
            <Field label={t('carForm.transmission')} required>
                <Dropdown name="transmission" options={TRANSMISSIONS.map(type => [type, t(`transmission.${type}`)])}
                          defaultValue={car?.transmission} placeholder={t('carForm.chooseTransmission')}/>
            </Field>
            <Field label={t('carForm.engineSize')}>
                <input name="engineSize" type="number" min={50} max={10000} step={1} inputMode="numeric"
                       defaultValue={car?.engineSize ?? ''}/>
            </Field>
            <Field label={t('carForm.power')}>
                <input name="power" type="number" min={1} max={2000} step={1} inputMode="numeric"
                       defaultValue={car?.power ?? ''}/>
            </Field>
            <Field label={t('carForm.color')} required>
                <Dropdown name="color" options={Object.keys(COLORS).map(color => [color, colorName(color)])}
                          defaultValue={car?.color} placeholder={t('carForm.chooseColor')}/>
            </Field>
            <Field label={t('carForm.municipality')} required>
                <Dropdown name="municipality" options={municipalityOptions()} defaultValue={car?.municipality}
                          placeholder={t('carForm.chooseMunicipality')}/>
            </Field>
            <Field label={t('carForm.price')} required className="full">
                <div className="input-group">
                    <input name="price" type="number" required min={1} step={0.01} defaultValue={car?.price ?? ''}
                           placeholder="0"/>
                    <Dropdown name="currency" options={CURRENCIES} defaultValue={car?.currency || 'EUR'}/>
                </div>
            </Field>
            <Field label={t('carForm.description')} className="full">
                <textarea name="description" maxLength={2000} rows={4} defaultValue={car?.description ?? ''}
                          placeholder={t('carForm.descriptionPlaceholder')}/>
            </Field>

            <div className="field full" ref={photosRef}>
                <span className="field-label">
                    {t('carForm.photos')}
                    <span className="required-mark" aria-hidden="true">*</span>
                </span>
                <div className="photo-manager">
                    {keptPhotoIds.map((photoId, index) => (
                        <PhotoTile key={photoId} src={savedPhotos.get(photoId)?.thumbnailUrl} cover={index === 0}
                                   coverLabel={t('carForm.cover')} removeLabel={t('carForm.removePhoto')}
                                   onRemove={() => setKeptPhotoIds(ids => ids.filter(id => id !== photoId))}/>
                    ))}
                    {newPhotos.map((photo, index) => (
                        <PhotoTile key={photo.key} src={photo.url} cover={!keptPhotoIds.length && index === 0}
                                   coverLabel={t('carForm.cover')} removeLabel={t('carForm.removePhoto')}
                                   onRemove={() => removeNewPhoto(photo.key)}/>
                    ))}
                    {photoCount < MAX_PHOTOS && (
                        <label className={`photo-add ${photoError && !photoCount ? 'missing' : ''}`}>
                            <input className="visually-hidden" type="file" accept="image/*" multiple
                                   onChange={addPhotos} disabled={preparing}/>
                            <span className="photo-add-plus" aria-hidden="true">+</span>
                            <span>{preparing ? t('carForm.preparingPhotos') : t('carForm.addPhotos')}</span>
                        </label>
                    )}
                </div>
                <span className="field-hint">{t('carForm.photosHint', {max: MAX_PHOTOS})}</span>
                {photoError && <div className="form-error" role="alert">{photoError}</div>}
            </div>

            <PromotionOptions car={car}/>
            <div className="form-actions full">
                <SubmitButton disabled={preparing}>{car ? t('saveChanges') : t('carForm.submitNew')}</SubmitButton>
                <button type="button" className="button secondary" onClick={onCancel}>{t('cancel')}</button>
            </div>
        </Form>
    );
}
