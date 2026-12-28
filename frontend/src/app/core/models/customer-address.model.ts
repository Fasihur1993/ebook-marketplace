export interface CustomerAddress {
  id: number;
  fullName: string;
  phoneNumber: string;
  addressLine1: string;
  addressLine2: string | null;
  landmark: string | null;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  defaultAddress: boolean;
}

export interface AddressRequest extends Omit<CustomerAddress, 'id'> {}
