import {emptyToNull, SELLER_TYPES} from '../constants.js';
import {useLanguage} from '../i18n/LanguageContext.jsx';
import Dropdown from './Dropdown.jsx';
import Field from './Field.jsx';
import {Form, SubmitButton} from './Form.jsx';

// Creating or editing the seller profile that buyers see next to your cars
export default function CustomerForm({customer = {}, submitLabel, onSubmit}) {
    const {t} = useLanguage();

    return (
        <Form className="form" onSubmit={values => onSubmit({
            name: values.name.trim(),
            sellerType: values.sellerType,
            phone: emptyToNull(values.phone),
            address: emptyToNull(values.address),
        })}>
            <Field label={t('profile.name')}>
                <input name="name" required maxLength={40} defaultValue={customer.name ?? ''}/>
            </Field>
            <Field label={t('profile.sellerType')}>
                <Dropdown name="sellerType" options={SELLER_TYPES.map(type => [type, t(`sellerType.${type}`)])}
                          defaultValue={customer.sellerType || 'INDIVIDUAL'}/>
            </Field>
            <Field label={t('profile.phone')} hint={t('optional')}>
                <input name="phone" type="tel" maxLength={20} defaultValue={customer.phone ?? ''}/>
            </Field>
            <Field label={t('profile.address')} hint={t('optional')}>
                <input name="address" maxLength={60} defaultValue={customer.address ?? ''}/>
            </Field>
            <div className="form-actions">
                <SubmitButton>{submitLabel}</SubmitButton>
            </div>
        </Form>
    );
}
