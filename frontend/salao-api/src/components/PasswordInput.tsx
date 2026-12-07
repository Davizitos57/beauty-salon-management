import { useState, type ComponentProps } from 'react'
import { Eye, EyeOff } from 'lucide-react'
import { Input } from './ui'

/** Campo de senha com o botão de mostrar/ocultar. */
export default function PasswordInput({ className = '', ...props }: Omit<ComponentProps<typeof Input>, 'type'>) {
  const [showPassword, setShowPassword] = useState(false)
  const toggleLabel = showPassword ? 'Ocultar senha' : 'Mostrar senha'

  return (
    <div className="relative">
      <Input {...props} type={showPassword ? 'text' : 'password'} className={`pr-12 ${className}`} />

      <button
        type="button"
        onClick={() => setShowPassword((prev) => !prev)}
        aria-label={toggleLabel}
        title={toggleLabel}
        aria-pressed={showPassword}
        className="
          absolute right-3 top-[43px] -translate-y-1/2
          flex h-8 w-8 items-center justify-center
          rounded-md border-0 bg-transparent p-0 shadow-none
          text-muted-foreground transition-colors
          hover:text-foreground
          focus:outline-none
          focus-visible:outline-2 focus-visible:outline-primary
        "
      >
        {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
      </button>
    </div>
  )
}
