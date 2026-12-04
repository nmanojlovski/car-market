import {useState} from 'react';
import {emptyToNull, SELLER_TYPES} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import Dropdown from './Dropdown.jsx';
import Field, {RequiredLegend} from './Field.jsx';
import {Form, SubmitButton} from './Form.jsx';
import LazyLocationMap from './LazyLocationMap.jsx';
import LocationSearch from './LocationSearch.jsx';

// Creating or editing the seller profile that buyers see next to your cars
export default function CustomerForm({customer = {}, submitLabel, onSubmit}) {
    const {t, cityOptions} = useLanguage();
    // Optional spot on the map: {lat, lng}, or null for none
    const [location, setLocation] = useState(
        customer.latitude != null && customer.longitude != null ? {lat: customer.latitude, lng: customer.longitude} : null);

    return (
        <Form className="form" onSubmit={values => onSubmit({
            name: values.name.trim(),
            sellerType: values.sellerType,
            phone: emptyToNull(values.phone),
            city: emptyToNull(values.city),
            latitude: location ? location.lat : null,
            longitude: location ? location.lng : null,
        })}>
            <RequiredLegend/>
            <Field label={t('profile.name')} required>
                <input name="name" required maxLength={40} defaultValue={customer.name ?? ''}/>
            </Field>
            <Field label={t('profile.sellerType')} required>
                <Dropdown name="sellerType" options={SELLER_TYPES.map(type => [type, t(`sellerType.${type}`)])}
                          defaultValue={customer.sellerType || 'INDIVIDUAL'}/>
            </Field>
            <Field label={t('profile.phone')}>
                <input name="phone" type="tel" maxLength={20} defaultValue={customer.phone ?? ''}/>
            </Field>
            <Field label={t('profile.city')} hint={t('profile.cityHint')}>
                <Dropdown name="city" required={false} options={cityOptions()} defaultValue={customer.city}
                          placeholder={t('profile.chooseCity')}/>
            </Field>
            <div className="field full">
                <span className="field-label">{t('profile.location')}</span>
                <LocationSearch onPick={setLocation}/>
                <LazyLocationMap position={location} onChange={setLocation} label={t('profile.location')}/>
                <span className="field-hint">{t('profile.locationHint')}</span>
                {location && (
                    <button type="button" className="button small secondary location-remove"
                            onClick={() => setLocation(null)}>
                        {t('profile.locationRemove')}
                    </button>
                )}
            </div>
            <div className="form-actions">
                <SubmitButton>{submitLabel}</SubmitButton>
            </div>
        </Form>
    );
}
