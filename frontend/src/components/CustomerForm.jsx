import {emptyToNull, SELLER_TYPES} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import Dropdown from './Dropdown.jsx';
import Field, {RequiredLegend} from './Field.jsx';
import {Form, SubmitButton} from './Form.jsx';

// Creating or editing the seller profile that buyers see next to your cars
export default function CustomerForm({customer = {}, submitLabel, onSubmit}) {
    const {t, cityOptions} = useLanguage();

    return (
        <Form className="form" onSubmit={values => onSubmit({
            name: values.name.trim(),
            sellerType: values.sellerType,
            phone: emptyToNull(values.phone),
            city: emptyToNull(values.city),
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
            <div className="form-actions">
                <SubmitButton>{submitLabel}</SubmitButton>
            </div>
        </Form>
    );
}
