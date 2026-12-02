import eventIcon from "./event-icon.png";

export function BrandIcon() {
  return (
    <img className="brand-mark" src={eventIcon} width={28} height={28} alt="" />
  );
}

export function BrandIconCredit() {
  return (
    <a
      className="brand-icon-credit"
      href="https://www.flaticon.com/free-icon/event_1458512"
    >
      Event icon by Flat-icons-com – Flaticon
    </a>
  );
}
